package com.example.sakuin.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sakuin.ui.theme.*

@Composable
fun RestoreScreen(
    cachedTransactions: Int,
    onReloadClick: () -> Unit,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Scaffold(containerColor = BackgroundColor,
        bottomBar = { SakuinBottomBar(selectedTab = "profil", onBerandaClick = onHomeClick, onProfileClick = onProfileClick) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp, vertical = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Kembali", tint = DarkText)
                }
                Spacer(Modifier.width(12.dp))
                Text("Data di perangkat", fontSize = 21.sp, color = DarkText)
            }
            Spacer(Modifier.height(32.dp))
            Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("Data dipulihkan otomatis", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = DarkText, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Transaksi tersimpan di SQLite dan tetap tersedia setelah aplikasi ditutup atau perangkat offline. Saat online, aplikasi mengambil data terbaru dari server.",
                        fontSize = 15.sp, color = SecondaryText, lineHeight = 22.sp, textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Text("$cachedTransactions transaksi tersedia di cache lokal", color = PrimaryGreen, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = onReloadClick, modifier = Modifier.fillMaxWidth().height(58.dp), shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)) {
                        Text("Muat ulang data", fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
