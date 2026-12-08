package com.example.sakuin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sakuin.R
import com.example.sakuin.data.*
import com.example.sakuin.ui.theme.*
import com.example.sakuin.util.CurrencyUtils

@Composable
fun TransactionDetailScreen(
    transaction: TransactionItem,
    categoryName: String,
    assetName: String,
    deleteError: String? = null,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteConfirm: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val isIncome = transaction.type == TransactionType.INCOME
    val amountColor = if (isIncome) PrimaryGreen else ExpenseRed

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // App bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            IconButton(onClick = onBackClick, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Kembali",
                    tint = DarkText
                )
            }
            Text("Detail transaksi", fontSize = 18.sp, color = DarkText)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Amount summary
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (isIncome) PaleGreen else PaleYellow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = DrawableMapper.categoryIcon(categoryName)),
                        contentDescription = categoryName,
                        tint = PrimaryGreen,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(text = transaction.title, fontSize = 18.sp, color = DarkText)

                Text(
                    text = CurrencyUtils.formatSignedIdr(transaction.amountMinorUnits, isIncome),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (isIncome) PaleGreen else PaleOrange)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isIncome) R.drawable.ic_arrow_income else R.drawable.ic_arrow_expense
                        ),
                        contentDescription = null,
                        tint = amountColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = transaction.type.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = amountColor
                    )
                }
            }

            // Sync status card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(PaleGreen)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PrimaryGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(
                                    id = if (transaction.isSynced) R.drawable.ic_status_synced else R.drawable.ic_status_offline
                                ),
                                contentDescription = null,
                                tint = White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = if (transaction.isSynced) "Tersinkron" else "Mode Offline",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryGreen
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(White)
                            .border(1.dp, if (transaction.isSynced) BorderColor else DangerBorder, RoundedCornerShape(100.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (transaction.isSynced) "Tersinkron ke cloud" else "Menunggu sinkronisasi",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryGreen
                        )
                    }
                }

                Text(
                    text = if (transaction.isSynced) {
                        "Data transaksi sudah tersimpan aman di cloud."
                    } else {
                        "Tersimpan di perangkat. Otomatis tersinkron ke cloud saat koneksi kembali."
                    },
                    fontSize = 11.sp,
                    color = SecondaryText,
                    lineHeight = 16.sp
                )
            }

            // Metadata card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(White)
                    .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DetailInfoRow("Jenis Transaksi", transaction.type.label)
                HorizontalDivider(color = BorderColor)
                DetailInfoRow("Kategori", categoryName)
                HorizontalDivider(color = BorderColor)
                DetailInfoRow("Aset", assetName)
                HorizontalDivider(color = BorderColor)
                DetailInfoRow("Tanggal", formatDateHeader(transaction.dateIso))
                HorizontalDivider(color = BorderColor)
                DetailInfoRow("Waktu", transaction.timeDisplay)
            }

            // Description
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Deskripsi", fontSize = 13.sp, color = DarkText)
                Text(
                    text = transaction.description.ifBlank { "Tidak ada deskripsi." },
                    fontSize = 14.sp,
                    color = SecondaryText,
                    lineHeight = 22.sp
                )
            }
        }

        if (deleteError != null) {
            Text(
                text = deleteError,
                color = DangerRed,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )
        }

        // Bottom Edit & Hapus actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onEditClick,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
            ) {
                Text("Edit", fontSize = 15.sp, color = White)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    painter = painterResource(id = R.drawable.ic_action_edit),
                    contentDescription = null,
                    tint = White,
                    modifier = Modifier.size(16.dp)
                )
            }

            Button(
                onClick = { showDeleteDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PaleOrange,
                    contentColor = ExpenseRed
                )
            ) {
                Text("Hapus", fontSize = 15.sp, color = ExpenseRed)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    painter = painterResource(id = R.drawable.ic_action_delete),
                    contentDescription = null,
                    tint = ExpenseRed,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = White,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Hapus transaksi?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "Saat offline, penghapusan diterapkan di perangkat dan akan disinkronkan ke cloud saat online. Data yang dihapus tidak dapat dipulihkan.",
                    fontSize = 14.sp,
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteConfirm()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteDialog = false },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderColor)
                ) {
                    Text("Batal", color = DarkText)
                }
            }
        )
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = SecondaryText)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = DarkText)
    }
}
