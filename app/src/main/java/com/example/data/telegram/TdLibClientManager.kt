package com.example.data.telegram

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.data.repository.SettingsRepository
import com.example.di.ApplicationScope
import com.example.domain.model.TelegramAuthState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject
import javax.inject.Singleton

data class BotChatInfo(
    val chatId: Long,
    val botUserId: Long,
    val username: String,
    val title: String
)

data class IncomingBotMessage(
    val chatId: Long,
    val messageId: Long,
    val text: String,
    val receivedAtMillis: Long
)

sealed interface SendMessageOutcome {
    data class Succeeded(val serverMessageId: Long) : SendMessageOutcome
    data class FloodWait(val waitSeconds: Int, val rawMessage: String) : SendMessageOutcome
    data class Failed(val code: Int, val message: String) : SendMessageOutcome
}

@Singleton
class TdLibClientManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    @ApplicationScope private val appScope: CoroutineScope
) {
    private val _authState = MutableStateFlow<TelegramAuthState>(TelegramAuthState.Initializing)
    val authState: StateFlow<TelegramAuthState> = _authState.asStateFlow()

    private val _incomingBotMessages = MutableSharedFlow<IncomingBotMessage>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val incomingBotMessages: SharedFlow<IncomingBotMessage> = _incomingBotMessages.asSharedFlow()

    @Volatile
    private var client: Client? = null

    @Volatile
    private var parametersSubmitted = false

    private val pendingMessageMutex = Any()
    private val pendingMessageResults = ConcurrentHashMap<Long, CompletableDeferred<SendMessageOutcome>>()
    private val earlyMessageResults = ConcurrentHashMap<Long, SendMessageOutcome>()
    private val replyWaiters = CopyOnWriteArrayList<Pair<Long, Channel<IncomingBotMessage>>>()

    fun registerReplyChannel(chatId: Long): Channel<IncomingBotMessage> {
        val channel = Channel<IncomingBotMessage>(Channel.UNLIMITED)
        replyWaiters.add(chatId to channel)
        return channel
    }

    fun unregisterReplyChannel(channel: Channel<IncomingBotMessage>) {
        replyWaiters.removeAll { it.second === channel }
        channel.close()
    }

    init {
        initializeClient()
    }

    @Synchronized
    fun initializeClient() {
        if (client != null) return
        parametersSubmitted = false
        _authState.value = TelegramAuthState.Initializing

        runCatching {
            Client.setLogMessageHandler(1) { verbosityLevel, message ->
                if (verbosityLevel <= 1) {
                    Log.w(TAG, "TDLib: $message")
                }
            }
            Client.execute(TdApi.SetLogVerbosityLevel(1))
        }

        client = Client.create(
            { obj -> handleUpdate(obj) },
            { e -> Log.e(TAG, "TDLib update exception", e) },
            { e -> Log.e(TAG, "TDLib default exception", e) }
        )
    }

    private fun handleUpdate(obj: TdApi.Object?) {
        if (obj == null) return
        when (obj.constructor) {
            TdApi.UpdateAuthorizationState.CONSTRUCTOR -> {
                val update = obj as TdApi.UpdateAuthorizationState
                onAuthorizationStateChanged(update.authorizationState)
            }
            TdApi.UpdateMessageSendSucceeded.CONSTRUCTOR -> {
                val update = obj as TdApi.UpdateMessageSendSucceeded
                completePendingSend(
                    oldMessageId = update.oldMessageId,
                    outcome = SendMessageOutcome.Succeeded(update.message.id)
                )
            }
            TdApi.UpdateMessageSendFailed.CONSTRUCTOR -> {
                val update = obj as TdApi.UpdateMessageSendFailed
                val outcome = mapErrorToOutcome(update.error)
                completePendingSend(
                    oldMessageId = update.oldMessageId,
                    outcome = outcome
                )
            }
            TdApi.UpdateNewMessage.CONSTRUCTOR -> {
                val update = obj as TdApi.UpdateNewMessage
                val msg = update.message
                if (!msg.isOutgoing) {
                    val text = extractMessageText(msg.content)
                    if (text.isNotBlank()) {
                        val incoming = IncomingBotMessage(
                            chatId = msg.chatId,
                            messageId = msg.id,
                            text = text,
                            receivedAtMillis = System.currentTimeMillis()
                        )
                        _incomingBotMessages.tryEmit(incoming)
                        for ((waiterChatId, channel) in replyWaiters) {
                            if (waiterChatId == msg.chatId) {
                                channel.trySend(incoming)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun completePendingSend(oldMessageId: Long, outcome: SendMessageOutcome) {
        synchronized(pendingMessageMutex) {
            val deferred = pendingMessageResults.remove(oldMessageId)
            if (deferred != null) {
                deferred.complete(outcome)
            } else {
                earlyMessageResults[oldMessageId] = outcome
            }
        }
    }

    private fun onAuthorizationStateChanged(state: TdApi.AuthorizationState) {
        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> {
                _authState.value = TelegramAuthState.WaitTdlibParameters
                appScope.launch {
                    val config = settingsRepository.getCurrentConfig()
                    val apiId = config.secrets.parsedApiId
                    val apiHash = config.secrets.apiHash.trim()
                    if (apiId != null && apiHash.isNotEmpty() && !parametersSubmitted) {
                        submitTdlibParameters(apiId, apiHash)
                    }
                }
            }
            is TdApi.AuthorizationStateWaitPhoneNumber -> {
                _authState.value = TelegramAuthState.WaitPhoneNumber
            }
            is TdApi.AuthorizationStateWaitCode -> {
                val desc = state.codeInfo?.let { info ->
                    "Code sent (${info.type?.javaClass?.simpleName?.removePrefix("AuthenticationCodeType") ?: "Telegram"})"
                } ?: "Verification code sent to your Telegram account"
                _authState.value = TelegramAuthState.WaitCode(deliveryDescription = desc)
            }
            is TdApi.AuthorizationStateWaitPassword -> {
                _authState.value = TelegramAuthState.WaitPassword(
                    passwordHint = state.passwordHint.orEmpty()
                )
            }
            is TdApi.AuthorizationStateReady -> {
                fetchCurrentUser()
            }
            is TdApi.AuthorizationStateLoggingOut -> {
                _authState.value = TelegramAuthState.LoggingOut
            }
            is TdApi.AuthorizationStateClosed -> {
                _authState.value = TelegramAuthState.Closed
                client = null
                parametersSubmitted = false
                initializeClient()
            }
            else -> Unit
        }
    }

    suspend fun submitTdlibParameters(apiId: Int, apiHash: String): Result<Unit> {
        val activeClient = client ?: run {
            initializeClient()
            client
        } ?: return Result.failure(IllegalStateException("TDLib client not initialized"))

        val dbDir = File(context.filesDir, "tdlib/db").apply { mkdirs() }
        val filesDir = File(context.filesDir, "tdlib/files").apply { mkdirs() }

        val params = TdApi.SetTdlibParameters(
            false,
            dbDir.absolutePath,
            filesDir.absolutePath,
            byteArrayOf(),
            true,
            true,
            true,
            false,
            apiId,
            apiHash.trim(),
            Locale.getDefault().language.ifBlank { "en" },
            "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            Build.VERSION.RELEASE ?: "14",
            "1.0"
        )

        parametersSubmitted = true
        return sendFunction(activeClient, params).map { Unit }.onFailure {
            parametersSubmitted = false
            _authState.value = TelegramAuthState.Error(it.message ?: "Failed to set TDLib parameters")
        }
    }

    suspend fun submitPhoneNumber(phoneNumber: String): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("TDLib client not ready"))
        val cleaned = phoneNumber.trim()
        if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Phone number is required"))
        return sendFunction(activeClient, TdApi.SetAuthenticationPhoneNumber(cleaned, null))
            .map { }
    }

    suspend fun submitOtpCode(code: String): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("TDLib client not ready"))
        val cleaned = code.trim()
        if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("OTP code is required"))
        return sendFunction(activeClient, TdApi.CheckAuthenticationCode(cleaned))
            .map { }
    }

    suspend fun submitPassword(password: String): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("TDLib client not ready"))
        return sendFunction(activeClient, TdApi.CheckAuthenticationPassword(password))
            .map { }
    }

    suspend fun logOut(): Result<Unit> {
        val activeClient = client ?: return Result.success(Unit)
        return sendFunction(activeClient, TdApi.LogOut()).map { }
    }

    private fun fetchCurrentUser() {
        val activeClient = client ?: return
        appScope.launch {
            sendFunction(activeClient, TdApi.GetMe())
                .onSuccess { obj ->
                    val user = obj as? TdApi.User
                    if (user != null) {
                        val fullName = listOfNotNull(
                            user.firstName?.takeIf { it.isNotBlank() },
                            user.lastName?.takeIf { it.isNotBlank() }
                        ).joinToString(" ").ifBlank { "Telegram User" }
                        val username = user.usernames?.activeUsernames?.firstOrNull()
                        _authState.value = TelegramAuthState.Ready(
                            userId = user.id,
                            displayName = fullName,
                            username = username,
                            phoneNumber = user.phoneNumber
                        )
                    }
                }
                .onFailure {
                    _authState.value = TelegramAuthState.Ready(
                        userId = 0L,
                        displayName = "Telegram User",
                        username = null,
                        phoneNumber = null
                    )
                }
        }
    }

    suspend fun resolveBotChat(botUsername: String): Result<BotChatInfo> {
        val activeClient = client ?: return Result.failure(IllegalStateException("TDLib client not initialized"))
        if (_authState.value !is TelegramAuthState.Ready) {
            return Result.failure(IllegalStateException("Telegram account is not logged in"))
        }
        val cleanUsername = botUsername.trim().removePrefix("@")
        if (cleanUsername.isEmpty()) {
            return Result.failure(IllegalArgumentException("Bot username is empty"))
        }

        val chatObj = sendFunction(activeClient, TdApi.SearchPublicChat(cleanUsername))
            .getOrElse { return Result.failure(it) }
        val chat = chatObj as? TdApi.Chat
            ?: return Result.failure(IllegalStateException("Could not find bot @$cleanUsername"))

        val privateChat = chat.type as? TdApi.ChatTypePrivate
            ?: return Result.failure(IllegalStateException("@$cleanUsername is not a private bot chat"))

        val userObj = sendFunction(activeClient, TdApi.GetUser(privateChat.userId))
            .getOrElse { return Result.failure(it) }
        val user = userObj as? TdApi.User
            ?: return Result.failure(IllegalStateException("Failed to inspect @$cleanUsername"))

        if (user.type !is TdApi.UserTypeBot) {
            return Result.failure(IllegalStateException("@$cleanUsername is a user/group, not a Telegram bot"))
        }

        sendFunction(activeClient, TdApi.OpenChat(chat.id))

        return Result.success(
            BotChatInfo(
                chatId = chat.id,
                botUserId = user.id,
                username = cleanUsername,
                title = chat.title.ifBlank { "@$cleanUsername" }
            )
        )
    }

    suspend fun sendMessageAndWaitConfirmation(
        chatId: Long,
        text: String,
        timeoutMs: Long = 30_000L
    ): SendMessageOutcome {
        val activeClient = client
            ?: return SendMessageOutcome.Failed(-1, "TDLib client not initialized")

        if (text.isBlank()) {
            return SendMessageOutcome.Failed(-2, "Cannot send blank message")
        }

        val inputContent = TdApi.InputMessageText(
            TdApi.FormattedText(text, null),
            null,
            true
        )
        val request = TdApi.SendMessage(
            chatId,
            null,
            null,
            null,
            null,
            inputContent
        )

        val initialResult = sendFunction(activeClient, request)
        val tempMessage = initialResult.getOrElse { err ->
            val floodSeconds = parseFloodWaitSeconds(err.message.orEmpty())
            return if (floodSeconds != null) {
                SendMessageOutcome.FloodWait(floodSeconds, err.message.orEmpty())
            } else {
                SendMessageOutcome.Failed(-1, err.message ?: "SendMessage failed")
            }
        } as? TdApi.Message ?: return SendMessageOutcome.Failed(-1, "Unexpected TDLib response")

        if (tempMessage.sendingState == null) {
            return SendMessageOutcome.Succeeded(tempMessage.id)
        }

        val deferred = synchronized(pendingMessageMutex) {
            val early = earlyMessageResults.remove(tempMessage.id)
            if (early != null) {
                return early
            }
            CompletableDeferred<SendMessageOutcome>().also {
                pendingMessageResults[tempMessage.id] = it
            }
        }

        val awaited = withTimeoutOrNull(timeoutMs) {
            deferred.await()
        }

        if (awaited == null) {
            pendingMessageResults.remove(tempMessage.id)
            return SendMessageOutcome.Failed(-3, "Timed out waiting for Telegram send confirmation")
        }
        return awaited
    }

    private suspend fun <T : TdApi.Object> sendFunction(
        activeClient: Client,
        function: TdApi.Function<T>
    ): Result<TdApi.Object> {
        val deferred = CompletableDeferred<Result<TdApi.Object>>()
        activeClient.send(function) { result ->
            when (result) {
                is TdApi.Error -> {
                    deferred.complete(
                        Result.failure(TdLibException(result.code, result.message ?: "TDLib Error ${result.code}"))
                    )
                }
                null -> {
                    deferred.complete(Result.failure(IllegalStateException("Null response from TDLib")))
                }
                else -> {
                    deferred.complete(Result.success(result))
                }
            }
        }
        return deferred.await()
    }

    private fun mapErrorToOutcome(error: TdApi.Error?): SendMessageOutcome {
        if (error == null) return SendMessageOutcome.Failed(-1, "Unknown send failure")
        val msg = error.message.orEmpty()
        val floodSeconds = if (error.code == 429 || msg.contains("FLOOD_WAIT", ignoreCase = true) || msg.contains("retry after", ignoreCase = true)) {
            parseFloodWaitSeconds(msg) ?: 30
        } else null

        return if (floodSeconds != null) {
            SendMessageOutcome.FloodWait(floodSeconds, msg)
        } else {
            SendMessageOutcome.Failed(error.code, msg.ifBlank { "Error code ${error.code}" })
        }
    }

    private fun extractMessageText(content: TdApi.MessageContent?): String {
        return when (content) {
            is TdApi.MessageText -> content.text?.text.orEmpty()
            is TdApi.MessagePhoto -> content.caption?.text.orEmpty().ifBlank { "[Photo]" }
            is TdApi.MessageDocument -> content.caption?.text.orEmpty().ifBlank { "[Document]" }
            else -> ""
        }
    }

    private fun parseFloodWaitSeconds(message: String): Int? {
        val regex = Regex("(?:FLOOD_WAIT_|retry after\\s+)(\\d+)", RegexOption.IGNORE_CASE)
        return regex.find(message)?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(1)
    }

    class TdLibException(val code: Int, message: String) : Exception(message)

    companion object {
        private const val TAG = "TdLibClientManager"
    }
}
