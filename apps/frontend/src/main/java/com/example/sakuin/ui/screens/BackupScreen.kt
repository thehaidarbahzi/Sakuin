package com.example.sakuin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sakuin.data.SyncState
import com.example.sakuin.ui.theme.*

@Composable
fun BackupScreen(
    pendingChanges: Int,
    syncState: SyncState,
    onSyncClick: () -> Unit,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Scaffold(
        containerColor = BackgroundColor,
        bottomBar = { SakuinBottomBar(selectedTab = "profil", onBerandaClick = onHomeClick, onProfileClick = onProfileClick) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp, vertical = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Kembali", tint = DarkText)
                }
                Spacer(Modifier.width(12.dp))
                Text("Sinkronisasi data", fontSize = 21.sp, color = DarkText)
            }
            Spacer(Modifier.height(32.dp))
            Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("Data tersimpan di perangkat", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = DarkText, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Perubahan transaksi disimpan di database SQLite pada perangkat. Saat koneksi tersedia, perubahan akan dikirim ke akunmu dan data server disegarkan.",
                        fontSize = 15.sp, color = SecondaryText, lineHeight = 22.sp, textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Column(Modifier.fillMaxWidth().background(PaleGreen, RoundedCornerShape(18.dp)).padding(18.dp)) {
                        Text("Menunggu sinkronisasi", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("$pendingChanges perubahan", color = PrimaryGreen, fontSize = 18.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            when (syncState) {
                                SyncState.SYNCED -> "Semua perubahan sudah tersinkron."
                                SyncState.SYNCING -> "Sedang mengirim perubahan ke server…"
                                SyncState.ERROR -> "Sinkronisasi gagal. Perubahan tetap tersimpan dan bisa dicoba lagi."
                                SyncState.OFFLINE -> "Menunggu koneksi internet."
                            },
                            color = SecondaryText, fontSize = 14.sp
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = onSyncClick, enabled = syncState != SyncState.SYNCING && pendingChanges > 0,
                        modifier = Modifier.fillMaxWidth().height(58.dp), shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)) {
                        Text(if (syncState == SyncState.SYNCING) "Menyinkronkan…" else "Sinkronkan sekarang", fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
