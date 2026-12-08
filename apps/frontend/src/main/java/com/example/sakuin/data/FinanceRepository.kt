package com.example.sakuin.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.sakuin.util.CurrencyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

private val transactionSyncLock = Any()

data class FinanceDashboardData(
    val transactions: List<TransactionItem>,
    val categories: List<CategoryItem>,
    val assets: List<AssetItem>,
    val syncState: SyncState,
    val errorMessage: String? = null
)

class FinanceRepository(
    private val sessionManager: SessionManager,
    context: Context,
    private val baseUrl: String = ApiConfig.BASE_URL
) {
    private val appContext = context.applicationContext
    private val localDb = LocalFinanceDatabase(appContext)

    private val defaultCategories = listOf(
        CategoryItem(1, "Makanan", TransactionType.EXPENSE), CategoryItem(2, "Kehidupan Sosial", TransactionType.EXPENSE),
        CategoryItem(3, "Hewan Peliharaan", TransactionType.EXPENSE), CategoryItem(4, "Transportasi", TransactionType.EXPENSE),
        CategoryItem(5, "Budaya", TransactionType.EXPENSE), CategoryItem(6, "Rumah Tangga", TransactionType.EXPENSE),
        CategoryItem(7, "Pakaian", TransactionType.EXPENSE), CategoryItem(8, "Kecantikan", TransactionType.EXPENSE),
        CategoryItem(9, "Kesehatan", TransactionType.EXPENSE), CategoryItem(10, "Pendidikan", TransactionType.EXPENSE),
        CategoryItem(11, "Hadiah", TransactionType.EXPENSE), CategoryItem(12, "Lainnya", TransactionType.EXPENSE),
        CategoryItem(13, "Uang Saku", TransactionType.INCOME), CategoryItem(14, "Gaji", TransactionType.INCOME),
        CategoryItem(15, "Beasiswa", TransactionType.INCOME), CategoryItem(16, "Bonus", TransactionType.INCOME),
        CategoryItem(17, "Hadiah", TransactionType.INCOME), CategoryItem(18, "Lainnya", TransactionType.INCOME)
    )
    private val defaultAssets = listOf(AssetItem(1, "Tunai"), AssetItem(2, "Bank"), AssetItem(3, "E-Wallet"))

    private fun isOfflineOnlyToken(token: String?): Boolean =
        token.isNullOrBlank() || token == "offline-demo" || token == SessionManager.OFFLINE_LOCAL_TOKEN

    suspend fun loadDashboard(): FinanceDashboardData = withContext(Dispatchers.IO) {
        val session = sessionManager.getSession()
        val userId = session?.id ?: 0L
        val cached = localDb.transactions(userId)
        if (session == null || isOfflineOnlyToken(session.token) || !hasNetwork()) {
            return@withContext FinanceDashboardData(cached, defaultCategories, defaultAssets, SyncState.OFFLINE)
        }

        val syncState = syncPendingInternal(session.id, session.token)
        val catsResult = getArray("/categories", session.token)
        val assetsResult = getArray("/assets", session.token)
        val txResult = getArray("/transactions", session.token)
        if (txResult.isFailure) {
            return@withContext FinanceDashboardData(localDb.transactions(userId), catsResult.getOrNull()?.let(::parseCategories).orEmpty().ifEmpty { defaultCategories }, assetsResult.getOrNull()?.let(::parseAssets).orEmpty().ifEmpty { defaultAssets }, if (syncState == SyncState.ERROR) syncState else SyncState.OFFLINE, txResult.exceptionOrNull()?.message)
        }
        val remote = txResult.getOrNull()?.let(::parseTransactions).orEmpty()
        localDb.cacheRemote(userId, remote)
        FinanceDashboardData(
            transactions = localDb.transactions(userId),
            categories = catsResult.getOrNull()?.let(::parseCategories).orEmpty().ifEmpty { defaultCategories },
            assets = assetsResult.getOrNull()?.let(::parseAssets).orEmpty().ifEmpty { defaultAssets },
            syncState = if (syncState == SyncState.ERROR) syncState else if (localDb.pendingCount(userId) == 0) SyncState.SYNCED else SyncState.OFFLINE
        )
    }

    suspend fun createTransaction(title: String, type: TransactionType, amountMinorUnits: Long, categoryId: Long, assetId: Long, dateIso: String, timeDisplay: String, description: String): Result<TransactionItem> = withContext(Dispatchers.IO) {
        val session = sessionManager.getSession()
        val userId = session?.id ?: 0L
        val localId = localDb.allocateLocalId(userId)
        val item = TransactionItem(localId, userId, categoryId, assetId, type, amountMinorUnits, title.trim(), dateIso, timeDisplay, description.trim(), isSynced = false)
        if (computeWalletBalance(userId) + item.signedDelta() < 0L) {
            return@withContext Result.failure(IllegalStateException("insufficient balance"))
        }
        val payload = item.toApiJson()
        if (session != null && !isOfflineOnlyToken(session.token) && hasNetwork()) {
            val result = sendJson("/transactions", "POST", session.token, payload)
            if (result.isSuccess) {
                val server = result.getOrThrow()
                val remoteId = server.optLong("id", localId)
                val saved = item.copy(id = remoteId, serverId = remoteId, userId = session.id, isSynced = true)
                localDb.save(saved, pending = false)
                return@withContext Result.success(saved)
            }
            val error = result.exceptionOrNull()!!
            if (error !is IOException) return@withContext Result.failure(error)
        }
        localDb.queue(item, "CREATE", payload)
        scheduleSync()
        Result.success(item)
    }

    suspend fun updateTransaction(item: TransactionItem): Result<TransactionItem> = withContext(Dispatchers.IO) {
        val session = sessionManager.getSession() ?: return@withContext Result.failure(IllegalStateException("Sesi tidak ditemukan"))
        val existing = localDb.transactions(session.id).firstOrNull { it.id == item.id }
        val projectedBalance = computeWalletBalance(session.id) - (existing?.signedDelta() ?: 0L) + item.signedDelta()
        if (projectedBalance < 0L) {
            return@withContext Result.failure(IllegalStateException("insufficient balance"))
        }
        val payload = item.toApiJson()
        val remoteId = item.serverId ?: localDb.serverId(session.id, item.id) ?: item.id.takeIf { it > 0 }
        if (remoteId != null && !isOfflineOnlyToken(session.token) && hasNetwork()) {
            val res = sendJson("/transactions/$remoteId", "PUT", session.token, payload)
            if (res.isSuccess) {
                val saved = item.copy(serverId = remoteId, isSynced = true)
                localDb.save(saved, false)
                return@withContext Result.success(saved)
            }
            val error = res.exceptionOrNull()!!
            if (error !is IOException) return@withContext Result.failure(error)
        }
        val saved = item.copy(serverId = remoteId, isSynced = false)
        localDb.queue(saved, if (remoteId == null && item.id < 0) "CREATE" else "UPDATE", payload, remoteId)
        scheduleSync()
        Result.success(saved)
    }

    suspend fun deleteTransaction(id: Long): Result<Unit> = withContext(Dispatchers.IO) {
        val session = sessionManager.getSession() ?: return@withContext Result.failure(IllegalStateException("Sesi tidak ditemukan"))
        val cached = localDb.transactions(session.id).firstOrNull { it.id == id }
            ?: return@withContext Result.failure(IllegalStateException("Transaksi tidak ditemukan di perangkat"))
        if (computeWalletBalance(session.id) - cached.signedDelta() < 0L) {
            return@withContext Result.failure(IllegalStateException("insufficient balance"))
        }
        val remoteId = cached.serverId ?: id.takeIf { it > 0 }
        if (remoteId == null) {
            localDb.queueDelete(session.id, id, JSONObject(), null)
            scheduleSync()
            return@withContext Result.success(Unit)
        }
        if (!isOfflineOnlyToken(session.token) && hasNetwork()) {
            val deleted = sendDelete("/transactions/$remoteId", session.token)
            if (deleted.isSuccess) {
                localDb.remove(session.id, id)
                return@withContext Result.success(Unit)
            }
            val error = deleted.exceptionOrNull()!!
            if (error !is IOException) return@withContext Result.failure(error)
        }
        localDb.queueDelete(session.id, id, cached.toApiJson(), remoteId)
        scheduleSync()
        Result.success(Unit)
    }

    suspend fun syncPending(): SyncState = withContext(Dispatchers.IO) {
        val session = sessionManager.getSession() ?: return@withContext SyncState.OFFLINE
        if (isOfflineOnlyToken(session.token) || !hasNetwork()) return@withContext SyncState.OFFLINE
        syncPendingInternal(session.id, session.token)
    }

    fun pendingChangeCount(): Int = sessionManager.getSession()?.let { localDb.pendingCount(it.id) } ?: 0

    private fun syncPendingInternal(userId: Long, token: String): SyncState = synchronized(transactionSyncLock) {
        var failed = false
        for (change in localDb.pending(userId)) {
            val result = when (change.action) {
                "CREATE" -> sendJson("/transactions", "POST", token, change.payload)
                "UPDATE" -> sendJson("/transactions/${change.serverId ?: change.localId}", "PUT", token, change.payload)
                "DELETE" -> sendDelete("/transactions/${change.serverId ?: change.localId}", token).map { JSONObject() }
                else -> Result.failure(IllegalStateException("Operasi sinkronisasi tidak dikenal"))
            }
            if (result.isSuccess) {
                val id = result.getOrNull()?.optLong("id")?.takeIf { it > 0 }
                localDb.complete(change, userId, id ?: change.serverId)
            } else {
                failed = true
                break // preserve operation order for this user's outbox
            }
        }
        if (failed) SyncState.ERROR else if (localDb.pendingCount(userId) > 0) SyncState.OFFLINE else SyncState.SYNCED
    }

    fun computeMonthlySummary(transactions: List<TransactionItem>): MonthlySummary {
        var income = 0L
        var expense = 0L
        transactions.forEach { if (it.type == TransactionType.INCOME) income = CurrencyUtils.addMinorUnits(income, it.amountMinorUnits) else expense = CurrencyUtils.addMinorUnits(expense, it.amountMinorUnits) }
        return MonthlySummary(CurrencyUtils.subtractMinorUnits(income, expense), income, expense)
    }

    private fun computeWalletBalance(userId: Long): Long =
        localDb.transactions(userId).fold(0L) { acc, tx ->
            CurrencyUtils.addMinorUnits(acc, tx.signedDelta())
        }

    private fun TransactionItem.signedDelta(): Long =
        if (type == TransactionType.INCOME) amountMinorUnits else -amountMinorUnits

    private fun TransactionItem.toApiJson() = JSONObject().apply {
        put("category_id", categoryId); put("asset_id", assetId); put("type", type.apiValue)
        put("amount", CurrencyUtils.toBackendMajorBigDecimal(amountMinorUnits)); put("title", title)
        put("transaction_date", "$dateIso${timeDisplay.toApiTimeOffset()}"); put("description", description)
    }

    private fun String.toApiTimeOffset(): String {
        val time = Regex("(\\d{1,2})[.:](\\d{2})").find(this)
        val hh = time?.groupValues?.get(1)?.padStart(2, '0') ?: "00"
        val mm = time?.groupValues?.get(2) ?: "00"
        return "T${hh}:${mm}:00+07:00"
    }

    private fun parseCategories(arr: JSONArray) = buildList {
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(CategoryItem(it.optLong("id"), it.optString("name"), TransactionType.fromApi(it.optString("type")))) }
    }
    private fun parseAssets(arr: JSONArray) = buildList {
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(AssetItem(it.optLong("id"), it.optString("name"))) }
    }
    private fun parseTransactions(arr: JSONArray) = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val rawDate = obj.optString("transaction_date")
            val date = rawDate.take(10)
            val time = if (rawDate.length >= 16 && rawDate[10] == 'T') "${rawDate.substring(11, 13)}.${rawDate.substring(14, 16)} WIB" else "00.00 WIB"
            val id = obj.optLong("id")
            add(TransactionItem(id, obj.optLong("user_id"), obj.optLong("category_id"), obj.optLong("asset_id"), TransactionType.fromApi(obj.optString("type")), CurrencyUtils.parseJsonAmountToMinorUnits(obj, "amount"), obj.optString("title"), date, time, obj.optString("description"), serverId = id))
        }
    }

    private fun getArray(path: String, token: String): Result<JSONArray> = request(path, "GET", token, null).mapCatching { raw ->
        val body = raw.trim()
        if (body.isEmpty() || body == "null") JSONArray() else JSONArray(body)
    }
    private fun sendJson(path: String, method: String, token: String, payload: JSONObject): Result<JSONObject> = request(path, method, token, payload).mapCatching { raw ->
        val body = raw.trim()
        if (body.isEmpty() || body == "null") JSONObject() else JSONObject(body)
    }
    private fun sendDelete(path: String, token: String): Result<Unit> = request(path, "DELETE", token, null).map { Unit }

    private fun request(path: String, method: String, token: String?, payload: JSONObject?): Result<String> {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
                requestMethod = method; connectTimeout = ApiConfig.CONNECT_TIMEOUT_MS; readTimeout = ApiConfig.READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                if (token != null) setRequestProperty("Authorization", "Bearer $token")
                if (payload != null) { doOutput = true; setRequestProperty("Content-Type", "application/json") }
            }
            if (payload != null) OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use(BufferedReader::readText).orEmpty()
            if (code in 200..299) Result.success(body) else {
                val message = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
                Result.failure(IllegalStateException(message.ifBlank { "HTTP $code" }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally { connection?.disconnect() }
    }

    private fun hasNetwork(): Boolean {
        val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun scheduleSync() { SyncScheduler.enqueue(appContext) }
}
