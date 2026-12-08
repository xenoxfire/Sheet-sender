package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.EncryptedSecrets
import com.example.domain.model.FullConfig
import com.example.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sheet_sender_settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cryptoManager: CryptoManager
) {
    private object Keys {
        val BOT_USERNAME = stringPreferencesKey("bot_username")
        val CMD_1 = stringPreferencesKey("cmd_1")
        val CMD_2 = stringPreferencesKey("cmd_2")
        val CMD_3 = stringPreferencesKey("cmd_3")
        val CMD_4 = stringPreferencesKey("cmd_4")
        val CMD_5 = stringPreferencesKey("cmd_5")
        val FIRST_ROW_IS_HEADER = booleanPreferencesKey("first_row_is_header")
        val MESSAGE_DELAY_MS = longPreferencesKey("message_delay_ms")
        val ROW_WAIT_MS = longPreferencesKey("row_wait_ms")
        val WAIT_FOR_BOT_REPLY = booleanPreferencesKey("wait_for_bot_reply")
        val BOT_REPLY_TIMEOUT_MS = longPreferencesKey("bot_reply_timeout_ms")
        val BOT_ERROR_KEYWORDS = stringPreferencesKey("bot_error_keywords")
        val THEME_MODE = stringPreferencesKey("theme_mode")

        // Encrypted at rest via AndroidKeyStore AES-256-GCM
        val ENC_API_ID = stringPreferencesKey("enc_api_id")
        val ENC_API_HASH = stringPreferencesKey("enc_api_hash")
        val ENC_PHONE = stringPreferencesKey("enc_phone")
        val ENC_WEB_APP_URL = stringPreferencesKey("enc_web_app_url")
        val ENC_SECRET_KEY = stringPreferencesKey("enc_secret_key")
    }

    val fullConfigFlow: Flow<FullConfig> = context.dataStore.data.map { prefs ->
        val settings = AppSettings(
            botUsername = prefs[Keys.BOT_USERNAME].orEmpty(),
            commands = listOf(
                prefs[Keys.CMD_1].orEmpty(),
                prefs[Keys.CMD_2].orEmpty(),
                prefs[Keys.CMD_3].orEmpty(),
                prefs[Keys.CMD_4].orEmpty(),
                prefs[Keys.CMD_5].orEmpty()
            ),
            firstRowIsHeader = prefs[Keys.FIRST_ROW_IS_HEADER] ?: true,
            messageDelayMs = (prefs[Keys.MESSAGE_DELAY_MS] ?: 1500L).coerceAtLeast(1000L),
            rowWaitMs = (prefs[Keys.ROW_WAIT_MS] ?: 10_000L).coerceAtLeast(1000L),
            waitForBotReply = prefs[Keys.WAIT_FOR_BOT_REPLY] ?: true,
            botReplyTimeoutMs = (prefs[Keys.BOT_REPLY_TIMEOUT_MS] ?: 2_500L).coerceIn(1000L, 30_000L),
            botErrorKeywords = prefs[Keys.BOT_ERROR_KEYWORDS] ?: "error,cancel,cancelled,canceled,failed,invalid",
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                runCatching { ThemeMode.valueOf(name) }.getOrNull()
            } ?: ThemeMode.SYSTEM
        )
        val secrets = EncryptedSecrets(
            apiId = cryptoManager.decrypt(prefs[Keys.ENC_API_ID].orEmpty()),
            apiHash = cryptoManager.decrypt(prefs[Keys.ENC_API_HASH].orEmpty()),
            phoneNumber = cryptoManager.decrypt(prefs[Keys.ENC_PHONE].orEmpty()),
            webAppUrl = cryptoManager.decrypt(prefs[Keys.ENC_WEB_APP_URL].orEmpty()),
            secretKey = cryptoManager.decrypt(prefs[Keys.ENC_SECRET_KEY].orEmpty())
        )
        FullConfig(settings = settings, secrets = secrets)
    }

    suspend fun saveSettings(settings: AppSettings) {
        val paddedCommands = (settings.commands + List(5) { "" }).take(5)
        context.dataStore.edit { prefs ->
            prefs[Keys.BOT_USERNAME] = settings.botUsername.trim()
            prefs[Keys.CMD_1] = paddedCommands[0]
            prefs[Keys.CMD_2] = paddedCommands[1]
            prefs[Keys.CMD_3] = paddedCommands[2]
            prefs[Keys.CMD_4] = paddedCommands[3]
            prefs[Keys.CMD_5] = paddedCommands[4]
            prefs[Keys.FIRST_ROW_IS_HEADER] = settings.firstRowIsHeader
            prefs[Keys.MESSAGE_DELAY_MS] = settings.messageDelayMs.coerceAtLeast(1000L)
            prefs[Keys.ROW_WAIT_MS] = settings.rowWaitMs.coerceAtLeast(1000L)
            prefs[Keys.WAIT_FOR_BOT_REPLY] = settings.waitForBotReply
            prefs[Keys.BOT_REPLY_TIMEOUT_MS] = settings.botReplyTimeoutMs.coerceIn(1000L, 30_000L)
            prefs[Keys.BOT_ERROR_KEYWORDS] = settings.botErrorKeywords
            prefs[Keys.THEME_MODE] = settings.themeMode.name
        }
    }

    suspend fun saveSecrets(secrets: EncryptedSecrets) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ENC_API_ID] = cryptoManager.encrypt(secrets.apiId.trim())
            prefs[Keys.ENC_API_HASH] = cryptoManager.encrypt(secrets.apiHash.trim())
            prefs[Keys.ENC_PHONE] = cryptoManager.encrypt(secrets.phoneNumber.trim())
            prefs[Keys.ENC_WEB_APP_URL] = cryptoManager.encrypt(secrets.webAppUrl.trim())
            prefs[Keys.ENC_SECRET_KEY] = cryptoManager.encrypt(secrets.secretKey.trim())
        }
    }

    suspend fun saveThemeMode(themeMode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }
}
