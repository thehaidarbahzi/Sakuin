package com.example.sakuin.data

import androidx.annotation.DrawableRes
import com.example.sakuin.R

enum class TransactionType(val apiValue: String, val label: String) {
    INCOME("income", "Pemasukan"),
    EXPENSE("expense", "Pengeluaran");

    companion object {
        fun fromApi(raw: String?): TransactionType =
            if (raw.equals("income", ignoreCase = true) || raw.equals("pemasukan", ignoreCase = true)) {
                INCOME
            } else {
                EXPENSE
            }
    }
}

enum class SyncState {
    SYNCED,
    SYNCING,
    OFFLINE,
    ERROR
}

data class CategoryItem(
    val id: Long,
    val name: String,
    val type: TransactionType
)

data class AssetItem(
    val id: Long,
    val name: String
)

data class TransactionItem(
    val id: Long,
    val userId: Long,
    val categoryId: Long,
    val assetId: Long,
    val type: TransactionType,
    val amountMinorUnits: Long,
    val title: String,
    val dateIso: String,       // YYYY-MM-DD
    val timeDisplay: String,   // e.g. "12.30 WIB"
    val description: String,
    val isSynced: Boolean = true,
    val serverId: Long? = null
)

data class MonthlySummary(
    val totalBalanceMinor: Long,
    val incomeMinor: Long,
    val expenseMinor: Long
)

object DrawableMapper {
    @DrawableRes
    fun categoryIcon(name: String): Int = when (name.trim().lowercase()) {
        "makanan", "makan", "kuliner" -> R.drawable.ic_cat_makanan
        "pendidikan", "kuliah", "buku" -> R.drawable.ic_cat_pendidikan
        "beasiswa" -> R.drawable.ic_cat_beasiswa
        "transportasi", "transport" -> R.drawable.ic_cat_transportasi
        "uang saku", "gaji", "bonus", "pemasukan" -> R.drawable.ic_cat_uang_saku
        "tempat tinggal", "rumah tangga", "kos", "sewa" -> R.drawable.ic_cat_tempat_tinggal
        else -> R.drawable.ic_cat_default
    }

    @DrawableRes
    fun assetIcon(name: String): Int = when (name.trim().lowercase()) {
        "tunai", "cash" -> R.drawable.ic_aset_tunai
        "bank", "rekening", "bca", "bri", "mandiri" -> R.drawable.ic_aset_bank
        "e-wallet", "ewallet", "gopay", "ovo", "dana" -> R.drawable.ic_aset_ewallet
        else -> R.drawable.ic_aset_default
    }
}
