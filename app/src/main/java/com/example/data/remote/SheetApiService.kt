package com.example.data.remote

import com.example.domain.model.SheetCheckResult
import com.example.domain.model.SheetRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SheetApiService @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    suspend fun fetchSheetRows(
        webAppUrl: String,
        secretKey: String,
        firstRowIsHeader: Boolean
    ): Result<SheetCheckResult> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedUrl = webAppUrl.trim()
            val baseHttpUrl = trimmedUrl.toHttpUrlOrNull()
                ?: error("Invalid Apps Script Web App URL.")
            val requestUrl = baseHttpUrl.newBuilder()
                .setQueryParameter("key", secretKey.trim())
                .build()

            val request = Request.Builder()
                .url(requestUrl)
                .get()
                .header("Accept", "application/json")
                .build()

            val bodyString = okHttpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("Sheet API HTTP ${response.code}: ${rawBody.take(180).ifBlank { response.message }}")
                }
                rawBody
            }

            if (bodyString.trimStart().startsWith("<")) {
                error("Apps Script returned HTML instead of JSON. Check Web App deployment permissions ('Anyone') and URL.")
            }

            val root = json.parseToJsonElement(bodyString)
            if (root is JsonObject) {
                val errMsg = root["error"]?.asCleanString()
                if (!errMsg.isNullOrBlank()) {
                    error("Sheet API error: $errMsg")
                }
            }

            val rowsArray: JsonArray = when (root) {
                is JsonObject -> {
                    root["rows"]?.jsonArray
                        ?: error("Response JSON missing 'rows' array.")
                }
                is JsonArray -> root
                else -> error("Unexpected Sheet API JSON format.")
            }

            val allRows = rowsArray.mapIndexed { index, element ->
                val cells = (element as? JsonArray)?.map { it.asCleanString() }.orEmpty()
                SheetRow(
                    sheetRowNumber = index + 1,
                    colA = cells.getOrElse(0) { "" },
                    colB = cells.getOrElse(1) { "" },
                    colC = cells.getOrElse(2) { "" },
                    colD = cells.getOrElse(3) { "" },
                    colE = cells.getOrElse(4) { "" }
                )
            }

            val headerRow = if (firstRowIsHeader && allRows.isNotEmpty()) allRows.first() else null
            val dataRows = if (firstRowIsHeader && allRows.isNotEmpty()) allRows.drop(1) else allRows

            val pendingCount = dataRows.count { !it.isDone }
            val doneCount = dataRows.count { it.isDone }
            val emptyCellRows = dataRows.filter { it.hasEmptyCells }

            SheetCheckResult(
                columnCount = 4,
                totalDataRows = dataRows.size,
                pendingCount = pendingCount,
                doneCount = doneCount,
                headerRow = headerRow,
                rows = dataRows,
                rowsWithEmptyCells = emptyCellRows,
                checkedAtMillis = System.currentTimeMillis()
            )
        }
    }

    suspend fun markRowDone(
        webAppUrl: String,
        secretKey: String,
        sheetRowNumber: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedUrl = webAppUrl.trim()
            val httpUrl = trimmedUrl.toHttpUrlOrNull()
                ?: error("Invalid Apps Script Web App URL.")

            val payload = buildJsonObject {
                put("key", secretKey.trim())
                put("row", sheetRowNumber)
            }.toString()

            val request = Request.Builder()
                .url(httpUrl)
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .header("Accept", "application/json")
                .build()

            val rawBody = okHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("Mark Done HTTP ${response.code}: ${body.take(180).ifBlank { response.message }}")
                }
                body
            }

            if (rawBody.trimStart().startsWith("<")) {
                error("Apps Script returned HTML on POST. Ensure Web App 'Execute as: Me' and 'Who has access: Anyone'.")
            }

            if (rawBody.isNotBlank()) {
                val parsed = runCatching { json.parseToJsonElement(rawBody) }.getOrNull()
                if (parsed is JsonObject) {
                    val errMsg = parsed["error"]?.asCleanString()
                    if (!errMsg.isNullOrBlank()) {
                        error("Mark Done API error: $errMsg")
                    }
                    val okFlag = parsed["ok"]?.let { (it as? JsonPrimitive)?.booleanOrNull }
                    val successFlag = parsed["success"]?.let { (it as? JsonPrimitive)?.booleanOrNull }
                    if (okFlag == false || successFlag == false) {
                        val msg = parsed["message"]?.asCleanString() ?: "Apps Script rejected row update."
                        error(msg)
                    }
                }
            }
        }
    }

    private fun JsonElement.asCleanString(): String = when (this) {
        is JsonNull -> ""
        is JsonPrimitive -> if (this.isString) this.content else this.content
        else -> this.toString()
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
