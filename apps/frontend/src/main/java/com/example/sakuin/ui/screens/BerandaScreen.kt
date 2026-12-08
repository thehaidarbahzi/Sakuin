package com.example.sakuin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sakuin.R
import com.example.sakuin.data.*
import com.example.sakuin.ui.theme.*
import com.example.sakuin.util.CurrencyUtils

private val INDONESIAN_MONTHS = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
)

@Composable
fun BerandaScreen(
    transactions: List<TransactionItem>,
    categories: List<CategoryItem>,
    assets: List<AssetItem>,
    syncState: SyncState,
    selectedYear: Int,
    selectedMonth: Int,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMonthYearSelected: (year: Int, month: Int) -> Unit,
    onRetrySync: () -> Unit,
    onTransactionClick: (TransactionItem) -> Unit,
    onAddClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    var showMonthYearPicker by remember { mutableStateOf(false) }
    var pickerYear by remember(selectedYear) { mutableIntStateOf(selectedYear) }
    val monthPrefix = "%04d-%02d".format(selectedYear, selectedMonth)
    val monthTransactions = remember(transactions, monthPrefix) {
        transactions.filter { it.dateIso.startsWith(monthPrefix) }
    }

    val summary = remember(transactions, monthTransactions) {
        var totalIncome = 0L
        var totalExpense = 0L
        for (tx in transactions) {
            if (tx.type == TransactionType.INCOME) {
                totalIncome = CurrencyUtils.addMinorUnits(totalIncome, tx.amountMinorUnits)
            } else {
                totalExpense = CurrencyUtils.addMinorUnits(totalExpense, tx.amountMinorUnits)
            }
        }
        var monthIncome = 0L
        var monthExpense = 0L
        for (tx in monthTransactions) {
            if (tx.type == TransactionType.INCOME) {
                monthIncome = CurrencyUtils.addMinorUnits(monthIncome, tx.amountMinorUnits)
            } else {
                monthExpense = CurrencyUtils.addMinorUnits(monthExpense, tx.amountMinorUnits)
            }
        }
        MonthlySummary(
            totalBalanceMinor = maxOf(0L, CurrencyUtils.subtractMinorUnits(totalIncome, totalExpense)),
            incomeMinor = monthIncome,
            expenseMinor = monthExpense
        )
    }

    val grouped = remember(monthTransactions) {
        monthTransactions.groupBy { it.dateIso }
    }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val assetMap = remember(assets) { assets.associateBy { it.id } }

    Scaffold(
        containerColor = BackgroundColor,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                shape = CircleShape,
                containerColor = AccentYellow,
                contentColor = PrimaryGreen,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_fab_add),
                    contentDescription = "Tambah Transaksi",
                    modifier = Modifier.size(24.dp),
                    tint = PrimaryGreen
                )
            }
        },
        bottomBar = {
            SakuinBottomBar(
                selectedTab = "beranda",
                onBerandaClick = {},
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Month selector
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPreviousMonth, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = "Bulan sebelumnya",
                            tint = DarkText
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                pickerYear = selectedYear
                                showMonthYearPicker = true
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_calendar),
                            contentDescription = null,
                            tint = DarkText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${INDONESIAN_MONTHS.getOrElse(selectedMonth - 1) { "Oktober" }} $selectedYear",
                            fontSize = 14.sp,
                            color = DarkText
                        )
                    }
                    IconButton(onClick = onNextMonth, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "Bulan berikutnya",
                            tint = DarkText
                        )
                    }
                }
            }

            // Dark green balance card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(PrimaryGreen)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Saldo",
                            fontSize = 12.sp,
                            color = BalanceSubtext
                        )
                        Icon(
                            imageVector = Icons.Outlined.Wallet,
                            contentDescription = null,
                            tint = BalanceSubtext,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = CurrencyUtils.formatIdr(summary.totalBalanceMinor),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = White
                    )

                    HorizontalDivider(color = White.copy(alpha = 0.15f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_arrow_income),
                                    contentDescription = null,
                                    tint = BalanceSubtext,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Pemasukan",
                                    fontSize = 11.sp,
                                    color = BalanceSubtext
                                )
                            }
                            Text(
                                text = CurrencyUtils.formatIdr(summary.incomeMinor),
                                fontSize = 15.sp,
                                color = White
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_arrow_expense),
                                    contentDescription = null,
                                    tint = BalanceSubtext,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Pengeluaran",
                                    fontSize = 11.sp,
                                    color = BalanceSubtext
                                )
                            }
                            Text(
                                text = CurrencyUtils.formatIdr(summary.expenseMinor),
                                fontSize = 15.sp,
                                color = White
                            )
                        }
                    }
                }
            }

            // Transaction heading + sync status pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transaksi",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    SyncStatusPill(syncState = syncState, onClick = onRetrySync)
                }
            }

            // Sync feedback banner
            item {
                SyncFeedbackBanner(syncState = syncState, onRetrySync = onRetrySync)
            }

            if (grouped.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada transaksi di bulan ini.",
                            fontSize = 14.sp,
                            color = SecondaryText
                        )
                    }
                }
            } else {
                grouped.forEach { (dateIso, dayItems) ->
                    item(key = "header_$dateIso") {
                        Text(
                            text = formatDateGroupHeader(dateIso),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SecondaryText,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(dayItems, key = { it.id }) { tx ->
                        val catName = categoryMap[tx.categoryId]?.name ?: "Lainnya"
                        val asetName = assetMap[tx.assetId]?.name ?: "Tunai"
                        TransactionRow(
                            tx = tx,
                            categoryName = catName,
                            assetName = asetName,
                            onClick = { onTransactionClick(tx) }
                        )
                    }
                }
            }
        }
    }

    if (showMonthYearPicker) {
        AlertDialog(
            onDismissRequest = { showMonthYearPicker = false },
            title = { Text("Pilih bulan dan tahun") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { if (pickerYear > 1900) pickerYear-- }) {
                            Icon(Icons.Outlined.ChevronLeft, contentDescription = "Tahun sebelumnya")
                        }
                        Text(pickerYear.toString(), fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { if (pickerYear < 9999) pickerYear++ }) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Tahun berikutnya")
                        }
                    }
                    for (row in 0 until 4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (column in 0 until 3) {
                                val month = row * 3 + column + 1
                                val abbreviations = listOf(
                                    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
                                    "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
                                )
                                val isSelected = pickerYear == selectedYear && month == selectedMonth
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        onMonthYearSelected(pickerYear, month)
                                        showMonthYearPicker = false
                                    },
                                    label = { Text(abbreviations[month - 1]) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMonthYearPicker = false }) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
private fun SyncStatusPill(syncState: SyncState, onClick: () -> Unit) {
    val (bg, dot, textColor, label) = when (syncState) {
        SyncState.SYNCED -> Quad(PaleGreen, PrimaryGreen, PrimaryGreen, "Tersinkron")
        SyncState.SYNCING -> Quad(SyncingYellow, PrimaryGreen, PrimaryGreen, "Menyinkronkan...")
        SyncState.OFFLINE -> Quad(PaleGreen, PrimaryGreen, PrimaryGreen, "Mode Offline")
        SyncState.ERROR -> Quad(PaleGreen, ExpenseRed, ExpenseRed, "Gagal Menyinkronkan")
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dot)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
private fun SyncFeedbackBanner(syncState: SyncState, onRetrySync: () -> Unit) {
    val (bg, iconRes, textColor, message) = when (syncState) {
        SyncState.SYNCED -> Quad(PaleGreen, R.drawable.ic_status_synced, PrimaryGreen, "Data berhasil disinkronkan.")
        SyncState.SYNCING -> Quad(SyncingYellow, R.drawable.ic_status_syncing, PrimaryGreen, "Koneksi kembali. Perubahan perangkat sedang disinkronkan ke cloud.")
        SyncState.OFFLINE -> Quad(PaleGreen, R.drawable.ic_status_offline, PrimaryGreen, "Data tersimpan di perangkat. Otomatis tersinkron saat online.")
        SyncState.ERROR -> Quad(ErrorBg, R.drawable.ic_status_error, ExpenseRed, "Data tetap aman tersimpan di perangkat. Sinkronisasi akan dicoba lagi.")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = message,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
            modifier = Modifier.weight(1f)
        )
        if (syncState == SyncState.ERROR || syncState == SyncState.OFFLINE) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (syncState == SyncState.ERROR) ExpenseRed else PrimaryGreen)
                    .clickable { onRetrySync() }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Coba lagi",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = White
                )
            }
        }
    }
}

@Composable
private fun TransactionRow(
    tx: TransactionItem,
    categoryName: String,
    assetName: String,
    onClick: () -> Unit
) {
    val isIncome = tx.type == TransactionType.INCOME
    val emblemBg = if (isIncome) PaleGreen else PaleYellow
    val amountColor = if (isIncome) PrimaryGreen else ExpenseRed

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(emblemBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = DrawableMapper.categoryIcon(categoryName)),
                contentDescription = categoryName,
                tint = PrimaryGreen,
                modifier = Modifier.size(19.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = tx.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = DarkText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$categoryName · $assetName",
                fontSize = 11.sp,
                color = SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = CurrencyUtils.formatSignedIdr(tx.amountMinorUnits, isIncome),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = amountColor
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (tx.isSynced) PaleGreen else PaleOrange)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (tx.isSynced) PrimaryGreen else WarningOrange)
                )
                Text(
                    text = if (tx.isSynced) "Tersinkron" else "Menunggu sinkronisasi",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (tx.isSynced) PrimaryGreen else DarkText
                )
            }
        }
    }
}

@Composable
fun SakuinBottomBar(
    selectedTab: String,
    onBerandaClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Surface(
        color = White,
        tonalElevation = 0.dp,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(72.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                iconRes = R.drawable.ic_nav_beranda,
                label = "Beranda",
                selected = selectedTab == "beranda",
                onClick = onBerandaClick
            )
            BottomNavItem(
                iconRes = R.drawable.ic_nav_profil,
                label = "Profil",
                selected = selectedTab == "profil",
                onClick = onProfileClick
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    iconRes: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val color = if (selected) PrimaryGreen else SecondaryText
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(if (selected) PaleGreen else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(21.dp)
            )
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = color
        )
    }
}

fun formatDateGroupHeader(dateIso: String): String {
    val cal = java.util.Calendar.getInstance()
    val todayIso = "%04d-%02d-%02d".format(
        cal.get(java.util.Calendar.YEAR),
        cal.get(java.util.Calendar.MONTH) + 1,
        cal.get(java.util.Calendar.DAY_OF_MONTH)
    )
    val parts = dateIso.split("-")
    if (parts.size != 3) return dateIso
    val day = parts[2].toIntOrNull() ?: return dateIso
    val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
    val monthName = INDONESIAN_MONTHS.getOrElse(monthIdx) { parts[1] }
    return if (dateIso == todayIso) "Hari ini, $day $monthName" else "$day $monthName ${parts[0]}"
}

fun formatDateHeader(dateIso: String): String {
    val parts = dateIso.split("-")
    if (parts.size != 3) return dateIso
    val day = parts[2].toIntOrNull() ?: return dateIso
    val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
    val monthName = INDONESIAN_MONTHS.getOrElse(monthIdx) { parts[1] }
    return "$day $monthName ${parts[0]}"
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
