package com.example.sakuin.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONObject

/** Durable device cache and outbox for transaction changes waiting on the API. */
class LocalFinanceDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "sakuin_finance.db",
    null,
    1
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE transactions (
            local_id INTEGER NOT NULL,
            user_id INTEGER NOT NULL,
            server_id INTEGER,
            category_id INTEGER NOT NULL,
            asset_id INTEGER NOT NULL,
            type TEXT NOT NULL,
            amount_minor INTEGER NOT NULL,
            title TEXT NOT NULL,
            date_iso TEXT NOT NULL,
            time_display TEXT NOT NULL,
            description TEXT NOT NULL,
            pending INTEGER NOT NULL DEFAULT 0,
            PRIMARY KEY(user_id, local_id)
        )""")
        db.execSQL("""CREATE TABLE outbox (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id INTEGER NOT NULL,
            local_id INTEGER NOT NULL,
            server_id INTEGER,
            action TEXT NOT NULL,
            payload TEXT NOT NULL
        )""")
        db.execSQL("CREATE INDEX outbox_user_order ON outbox(user_id, id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    @Synchronized
    fun transactions(userId: Long): List<TransactionItem> {
        val result = mutableListOf<TransactionItem>()
        readableDatabase.query("transactions", null, "user_id=?", arrayOf(userId.toString()), null, null, "date_iso DESC, local_id DESC").use { c ->
            while (c.moveToNext()) result += TransactionItem(
                id = c.getLong(c.getColumnIndexOrThrow("local_id")),
                userId = c.getLong(c.getColumnIndexOrThrow("user_id")),
                categoryId = c.getLong(c.getColumnIndexOrThrow("category_id")),
                assetId = c.getLong(c.getColumnIndexOrThrow("asset_id")),
                type = TransactionType.fromApi(c.getString(c.getColumnIndexOrThrow("type"))),
                amountMinorUnits = c.getLong(c.getColumnIndexOrThrow("amount_minor")),
                title = c.getString(c.getColumnIndexOrThrow("title")),
                dateIso = c.getString(c.getColumnIndexOrThrow("date_iso")),
                timeDisplay = c.getString(c.getColumnIndexOrThrow("time_display")),
                description = c.getString(c.getColumnIndexOrThrow("description")),
                isSynced = c.getInt(c.getColumnIndexOrThrow("pending")) == 0,
                serverId = c.getLong(c.getColumnIndexOrThrow("server_id")).takeIf { !c.isNull(c.getColumnIndexOrThrow("server_id")) }
            )
        }
        return result
    }

    @Synchronized
    fun save(item: TransactionItem, pending: Boolean) {
        val values = item.toValues(pending)
        writableDatabase.insertWithOnConflict("transactions", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    @Synchronized
    fun queue(item: TransactionItem, action: String, payload: JSONObject, serverId: Long? = null) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.insertWithOnConflict("transactions", null, item.toValues(true), SQLiteDatabase.CONFLICT_REPLACE)
            putOutbox(db, item.userId, item.id, action, payload, serverId)
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    @Synchronized
    fun cacheRemote(userId: Long, remote: List<TransactionItem>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val remoteIds = remote.map { it.id }.toSet()
            // Remove stale server rows while keeping local edits and creates intact.
            if (remoteIds.isEmpty()) {
                db.delete("transactions", "user_id=? AND pending=0", arrayOf(userId.toString()))
            } else {
                val placeholders = remoteIds.joinToString(",") { "?" }
                db.delete("transactions", "user_id=? AND pending=0 AND server_id IS NOT NULL AND server_id NOT IN ($placeholders)", arrayOf(userId.toString(), *remoteIds.map { it.toString() }.toTypedArray()))
            }
            remote.forEach { item ->
                val deletedLocally = db.rawQuery(
                    "SELECT 1 FROM outbox WHERE user_id=? AND server_id=? AND action='DELETE'",
                    arrayOf(userId.toString(), item.id.toString())
                ).use { it.moveToFirst() }
                if (deletedLocally) return@forEach
                val existing = db.rawQuery("SELECT local_id, pending FROM transactions WHERE user_id=? AND server_id=?", arrayOf(userId.toString(), item.id.toString())).use { c ->
                    if (c.moveToFirst()) c.getLong(0) to (c.getInt(1) == 1) else null
                }
                if (existing?.second != true) {
                    val localId = existing?.first ?: item.id
                    db.insertWithOnConflict("transactions", null, item.copy(id = localId, serverId = item.id, userId = userId).toValues(false), SQLiteDatabase.CONFLICT_REPLACE)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun queueDelete(userId: Long, localId: Long, payload: JSONObject, serverId: Long?) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val existing = db.rawQuery("SELECT action FROM outbox WHERE user_id=? AND local_id=? ORDER BY id", arrayOf(userId.toString(), localId.toString())).use { c -> if (c.moveToFirst()) c.getString(0) else null }
            db.delete("outbox", "user_id=? AND local_id=?", arrayOf(userId.toString(), localId.toString()))
            if (existing == "CREATE" && serverId == null) {
                db.delete("transactions", "user_id=? AND local_id=?", arrayOf(userId.toString(), localId.toString()))
            } else {
                putOutbox(db, userId, localId, "DELETE", payload, serverId)
                db.delete("transactions", "user_id=? AND local_id=?", arrayOf(userId.toString(), localId.toString()))
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    private fun putOutbox(db: SQLiteDatabase, userId: Long, localId: Long, action: String, payload: JSONObject, serverId: Long?) {
        val existing = db.rawQuery("SELECT action FROM outbox WHERE user_id=? AND local_id=? ORDER BY id", arrayOf(userId.toString(), localId.toString())).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        val finalAction = if (existing == "CREATE" && action == "UPDATE") "CREATE" else action
        db.delete("outbox", "user_id=? AND local_id=?", arrayOf(userId.toString(), localId.toString()))
        db.insert("outbox", null, ContentValues().apply {
            put("user_id", userId); put("local_id", localId); put("action", finalAction); put("payload", payload.toString())
            if (serverId != null) put("server_id", serverId)
        })
    }

    data class PendingChange(val rowId: Long, val localId: Long, val serverId: Long?, val action: String, val payload: JSONObject)

    @Synchronized
    fun pending(userId: Long): List<PendingChange> = buildList {
        readableDatabase.query("outbox", null, "user_id=?", arrayOf(userId.toString()), null, null, "id ASC").use { c ->
            while (c.moveToNext()) add(PendingChange(
                c.getLong(c.getColumnIndexOrThrow("id")),
                c.getLong(c.getColumnIndexOrThrow("local_id")),
                c.getLong(c.getColumnIndexOrThrow("server_id")).takeIf { !c.isNull(c.getColumnIndexOrThrow("server_id")) },
                c.getString(c.getColumnIndexOrThrow("action")),
                JSONObject(c.getString(c.getColumnIndexOrThrow("payload")))
            ))
        }
    }

    @Synchronized
    fun complete(change: PendingChange, userId: Long, serverId: Long? = null) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val completedRow = db.delete("outbox", "id=?", arrayOf(change.rowId.toString())) > 0
            if (!completedRow) {
                // A newer local edit replaced this outbox row while its request was in flight.
                // The server may have accepted a CREATE, so turn the replacement into an UPDATE.
                if (change.action == "CREATE" && serverId != null) {
                    db.execSQL("UPDATE transactions SET server_id=?, pending=1 WHERE user_id=? AND local_id=?", arrayOf<Any?>(serverId, userId, change.localId))
                    db.execSQL("UPDATE outbox SET action='UPDATE', server_id=? WHERE user_id=? AND local_id=?", arrayOf<Any?>(serverId, userId, change.localId))
                }
                db.setTransactionSuccessful()
                return
            }
            if (change.action == "DELETE") {
                db.delete("transactions", "user_id=? AND local_id=?", arrayOf(userId.toString(), change.localId.toString()))
            } else {
                val targetServerId = serverId ?: change.serverId
                db.execSQL("UPDATE transactions SET pending=0, server_id=? WHERE user_id=? AND local_id=?", arrayOf<Any?>(targetServerId, userId, change.localId))
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    @Synchronized
    fun remove(userId: Long, localId: Long) {
        writableDatabase.delete("transactions", "user_id=? AND local_id=?", arrayOf(userId.toString(), localId.toString()))
    }

    @Synchronized
    fun pendingCount(userId: Long): Int = readableDatabase.rawQuery("SELECT COUNT(*) FROM outbox WHERE user_id=?", arrayOf(userId.toString())).use { if (it.moveToFirst()) it.getInt(0) else 0 }

    @Synchronized
    fun allocateLocalId(userId: Long): Long = readableDatabase.rawQuery(
        "SELECT MIN(local_id) FROM transactions WHERE user_id=? AND local_id<0",
        arrayOf(userId.toString())
    ).use { cursor -> if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) - 1 else -1L }

    @Synchronized
    fun serverId(userId: Long, localId: Long): Long? = readableDatabase.rawQuery(
        "SELECT server_id FROM transactions WHERE user_id=? AND local_id=?",
        arrayOf(userId.toString(), localId.toString())
    ).use { cursor -> if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null }

    private fun TransactionItem.toValues(pending: Boolean) = ContentValues().apply {
        put("local_id", id); put("user_id", userId)
        val remoteId = serverId ?: id.takeIf { it > 0 }
        if (remoteId != null) put("server_id", remoteId) else putNull("server_id")
        put("category_id", categoryId); put("asset_id", assetId); put("type", type.apiValue)
        put("amount_minor", amountMinorUnits); put("title", title); put("date_iso", dateIso)
        put("time_display", timeDisplay); put("description", description); put("pending", if (pending) 1 else 0)
    }
}
