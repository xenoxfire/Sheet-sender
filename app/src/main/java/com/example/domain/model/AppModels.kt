package com.example.domain.model

import kotlinx.serialization.Serializable
import java.security.MessageDigest

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class AppSettings(
    val botUsername: String = "",
    val commands: List<String> = listOf("", "", "", "", ""),
    val firstRowIsHeader: Boolean = true,
    val messageDelayMs: Long = 1500L,
    val rowWaitMs: Long = 10_000L,
    val waitForBotReply: Boolean = true,
    val botReplyTimeoutMs: Long = 2_500L,
    val botErrorKeywords: String = "error,cancel,cancelled,canceled,failed,invalid",
    val themeMode: ThemeMode = ThemeMode.SYSTEM
) {
    val activeCommands: List<String>
        get() = commands.map { it.trim() }.filter { it.isNotEmpty() }

    val parsedErrorKeywords: List<String>
        get() = botErrorKeywords.split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
}

data class EncryptedSecrets(
    val apiId: String = "",
    val apiHash: String = "",
    val phoneNumber: String = "",
    val webAppUrl: String = "",
    val secretKey: String = ""
) {
    val parsedApiId: Int?
        get() = apiId.trim().toIntOrNull()?.takeIf { it > 0 }
}

data class FullConfig(
    val settings: AppSettings = AppSettings(),
    val secrets: EncryptedSecrets = EncryptedSecrets()
) {
    val isSheetConfigured: Boolean
        get() = secrets.webAppUrl.isNotBlank() && secrets.secretKey.isNotBlank()

    val isBotConfigured: Boolean
        get() = settings.botUsername.trim().removePrefix("@").isNotBlank()

    val isTelegramCredentialsConfigured: Boolean
        get() = secrets.parsedApiId != null && secrets.apiHash.isNotBlank()
}

@Serializable
data class SheetRow(
    val sheetRowNumber: Int,
    val colA: String,
    val colB: String,
    val colC: String,
    val colD: String,
    val colE: String
) {
    val isDone: Boolean
        get() = colE.trim().isNotEmpty()

    val emptyDataColumns: List<String>
        get() = buildList {
            if (colA.isBlank()) add("A")
            if (colB.isBlank()) add("B")
            if (colC.isBlank()) add("C")
            if (colD.isBlank()) add("D")
        }

    val hasEmptyCells: Boolean
        get() = emptyDataColumns.isNotEmpty()

    fun dataValuesInOrder(): List<Pair<String, String>> = listOf(
        "A" to colA.trim(),
        "B" to colB.trim(),
        "C" to colC.trim(),
        "D" to colD.trim()
    )

    fun contentHash(): String {
        val normalized = "${colA.trim()}\u0000${colB.trim()}\u0000${colC.trim()}\u0000${colD.trim()}"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

data class SheetCheckResult(
    val columnCount: Int = 4,
    val totalDataRows: Int = 0,
    val pendingCount: Int = 0,
    val doneCount: Int = 0,
    val headerRow: SheetRow? = null,
    val rows: List<SheetRow> = emptyList(),
    val rowsWithEmptyCells: List<SheetRow> = emptyList(),
    val checkedAtMillis: Long = System.currentTimeMillis()
) {
    val summaryHeaderText: String
        get() = "$columnCount Columns & $totalDataRows rows"
}
