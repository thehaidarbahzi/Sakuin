package com.example.sakuin.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sakuin.R
import com.example.sakuin.data.*
import com.example.sakuin.ui.theme.*
import com.example.sakuin.util.CurrencyUtils
import java.util.Calendar

private fun nowTimeDisplay(calendar: Calendar): String = "%02d.%02d WIB".format(
    calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE)
)

private fun isTimeAfterNow(value: String, now: Calendar): Boolean {
    val match = Regex("(\\d{1,2})[.:](\\d{2})").find(value) ?: return false
    val selectedMinutes = match.groupValues[1].toInt() * 60 + match.groupValues[2].toInt()
    val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    return selectedMinutes > currentMinutes
}

@Composable
fun TransactionFormScreen(
    existing: TransactionItem?,
    categories: List<CategoryItem>,
    assets: List<AssetItem>,
    syncState: SyncState,
    onBackClick: () -> Unit,
    onSave: (
        type: TransactionType,
        amountMinorUnits: Long,
        title: String,
        dateIso: String,
        timeDisplay: String,
        categoryId: Long,
        assetId: Long,
        description: String,
        onFailure: (String) -> Unit
    ) -> Unit
) {
    val isEdit = existing != null
    val context = LocalContext.current
    val initialDateTime = remember(existing?.id) { Calendar.getInstance() }

    var selectedType by remember { mutableStateOf(existing?.type ?: TransactionType.EXPENSE) }
    var amountText by remember {
        mutableStateOf(existing?.let { CurrencyUtils.formatInputMajor(it.amountMinorUnits) } ?: "")
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var dateIso by remember(existing?.id) {
        mutableStateOf(existing?.dateIso ?: "%04d-%02d-%02d".format(
            initialDateTime.get(Calendar.YEAR),
            initialDateTime.get(Calendar.MONTH) + 1,
            initialDateTime.get(Calendar.DAY_OF_MONTH)
        ))
    }
    var timeDisplay by remember(existing?.id) {
        mutableStateOf(existing?.timeDisplay ?: "%02d.%02d WIB".format(
            initialDateTime.get(Calendar.HOUR_OF_DAY),
            initialDateTime.get(Calendar.MINUTE)
        ))
    }
    var selectedCategoryId by remember {
        mutableStateOf(existing?.categoryId ?: categories.firstOrNull { it.type == selectedType }?.id ?: 1L)
    }
    var selectedAssetId by remember {
        mutableStateOf(existing?.assetId ?: assets.firstOrNull()?.id ?: 1L)
    }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showCategoryMenu by remember { mutableStateOf(false) }
    var showAssetMenu by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val hasUnsavedChanges = remember(
        selectedType, amountText, title, dateIso, timeDisplay, selectedCategoryId, selectedAssetId, description
    ) {
        if (existing == null) {
            amountText.isNotBlank() || title.isNotBlank() || description.isNotBlank()
        } else {
            selectedType != existing.type ||
                amountText != CurrencyUtils.formatInputMajor(existing.amountMinorUnits) ||
                title != existing.title ||
                dateIso != existing.dateIso ||
                timeDisplay != existing.timeDisplay ||
                selectedCategoryId != existing.categoryId ||
                selectedAssetId != existing.assetId ||
                description != existing.description
        }
    }

    val handleBack = {
        if (hasUnsavedChanges) showDiscardDialog = true else onBackClick()
    }

    BackHandler(onBack = handleBack)

    val filteredCategories = remember(categories, selectedType) {
        categories.filter { it.type == selectedType }.ifEmpty { categories }
    }
    val selectedCategory = filteredCategories.firstOrNull { it.id == selectedCategoryId }
        ?: filteredCategories.firstOrNull()
    val selectedAsset = assets.firstOrNull { it.id == selectedAssetId } ?: assets.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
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
            IconButton(onClick = handleBack, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Kembali",
                    tint = DarkText
                )
            }
            Text(
                text = if (isEdit) "Edit Transaksi" else "Tambah Transaksi",
                fontSize = 18.sp,
                color = DarkText
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Jenis Transaksi
            Text("Jenis Transaksi", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DarkText)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PaleGreen)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TransactionType.entries.forEach { type ->
                    val active = selectedType == type
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) PrimaryGreen else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable {
                                selectedType = type
                                val matching = categories.firstOrNull { it.type == type }
                                if (matching != null) selectedCategoryId = matching.id
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (type == TransactionType.INCOME) R.drawable.ic_arrow_income else R.drawable.ic_arrow_expense
                            ),
                            contentDescription = null,
                            tint = if (active) White else SecondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = type.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (active) White else SecondaryText
                        )
                    }
                }
            }

            // Nominal (Rp)
            Text("Nominal (Rp)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DarkText)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(White)
                    .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Rp", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = PrimaryGreen)
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (amountText.isEmpty()) {
                        Text(
                            text = "0",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = SecondaryText
                        )
                    }
                    BasicTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it
                            errorMessage = null
                        },
                        textStyle = TextStyle(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(PrimaryGreen),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Judul
            Text("Judul", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DarkText)
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMessage = null
                },
                placeholder = { Text("Contoh: Makan siang di kantin", color = SecondaryText) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = White,
                    focusedContainerColor = White,
                    unfocusedBorderColor = BorderColor,
                    focusedBorderColor = PrimaryGreen
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Tanggal & Waktu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1.6f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tanggal", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DarkText)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(White)
                            .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                            .clickable {
                                val cal = Calendar.getInstance()
                                val parts = dateIso.split("-").mapNotNull { it.toIntOrNull() }
                                val initialYear = parts.getOrNull(0) ?: cal.get(Calendar.YEAR)
                                val initialMonth = (parts.getOrNull(1) ?: (cal.get(Calendar.MONTH) + 1)) - 1
                                val initialDay = parts.getOrNull(2) ?: cal.get(Calendar.DAY_OF_MONTH)
                                val picker = DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val selectedDate = "%04d-%02d-%02d".format(y, m + 1, d)
                                        val today = Calendar.getInstance()
                                        val todayIso = "%04d-%02d-%02d".format(
                                            today.get(Calendar.YEAR), today.get(Calendar.MONTH) + 1, today.get(Calendar.DAY_OF_MONTH)
                                        )
                                        dateIso = selectedDate
                                        if (selectedDate == todayIso && isTimeAfterNow(timeDisplay, today)) {
                                            timeDisplay = nowTimeDisplay(today)
                                            errorMessage = "Waktu transaksi tidak boleh melewati waktu sekarang."
                                        } else {
                                            errorMessage = null
                                        }
                                    },
                                    initialYear,
                                    initialMonth,
                                    initialDay
                                )
                                picker.datePicker.maxDate = cal.timeInMillis
                                picker.show()
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_calendar),
                            contentDescription = null,
                            tint = DarkText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(formatDateHeader(dateIso), fontSize = 13.sp, color = DarkText)
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Waktu", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DarkText)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(White)
                            .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                            .clickable {
                                val cal = Calendar.getInstance()
                                val timeParts = Regex("(\\d{1,2})[.:](\\d{2})").find(timeDisplay)?.groupValues
                                val initialHour = timeParts?.getOrNull(1)?.toIntOrNull() ?: cal.get(Calendar.HOUR_OF_DAY)
                                val initialMinute = timeParts?.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.MINUTE)
                                TimePickerDialog(
                                    context,
                                    { _, h, min ->
                                        val selectedTime = "%02d.%02d WIB".format(h, min)
                                        val today = Calendar.getInstance()
                                        val todayIso = "%04d-%02d-%02d".format(
                                            today.get(Calendar.YEAR), today.get(Calendar.MONTH) + 1, today.get(Calendar.DAY_OF_MONTH)
                                        )
                                        if (dateIso == todayIso && isTimeAfterNow(selectedTime, today)) {
                                            timeDisplay = nowTimeDisplay(today)
                                            errorMessage = "Waktu transaksi tidak boleh melewati waktu sekarang."
                                        } else {
                                            timeDisplay = selectedTime
                                            errorMessage = null
                                        }
                                    },
                                    initialHour,
                                    initialMinute,
                                    true
                                ).show()
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = null,
                            tint = DarkText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(timeDisplay, fontSize = 12.sp, color = DarkText)
                    }
                }
            }

            // Kategori Dropdown
            Text("Kategori", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DarkText)
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(White)
                        .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                        .clickable { showCategoryMenu = true }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedCategory?.name ?: "Pilih kategori",
                        fontSize = 14.sp,
                        color = if (selectedCategory != null) DarkText else SecondaryText
                    )
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = SecondaryText)
                }
                DropdownMenu(
                    expanded = showCategoryMenu,
                    onDismissRequest = { showCategoryMenu = false }
                ) {
                    filteredCategories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.name) },
                            onClick = {
                                selectedCategoryId = cat.id
                                showCategoryMenu = false
                            }
                        )
                    }
                }
            }

            // Aset Dropdown
            Text("Aset", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DarkText)
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(White)
                        .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                        .clickable { showAssetMenu = true }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedAsset?.name ?: "Pilih aset",
                        fontSize = 14.sp,
                        color = if (selectedAsset != null) DarkText else SecondaryText
                    )
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = SecondaryText)
                }
                DropdownMenu(
                    expanded = showAssetMenu,
                    onDismissRequest = { showAssetMenu = false }
                ) {
                    assets.forEach { asset ->
                        DropdownMenuItem(
                            text = { Text(asset.name) },
                            onClick = {
                                selectedAssetId = asset.id
                                showAssetMenu = false
                            }
                        )
                    }
                }
            }

            // Deskripsi
            Text("Deskripsi", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DarkText)
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = { Text("Tambahkan catatan transaksi", color = SecondaryText) },
                minLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = White,
                    focusedContainerColor = White,
                    unfocusedBorderColor = BorderColor,
                    focusedBorderColor = PrimaryGreen
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Sync status banner (shown for both online and offline/error states)
            val isOfflineOrError = syncState == SyncState.OFFLINE || syncState == SyncState.ERROR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PaleGreen)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                            id = if (isOfflineOrError) R.drawable.ic_status_offline else R.drawable.ic_status_synced
                        ),
                        contentDescription = null,
                        tint = White,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (isOfflineOrError) {
                        Text(
                            text = "Mode Offline",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DarkText
                        )
                        Text(
                            text = "Setelah disimpan: Menunggu sinkronisasi. Otomatis ke cloud saat online.",
                            fontSize = 11.sp,
                            color = SecondaryText
                        )
                    } else {
                        Text(
                            text = "Tersinkron",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DarkText
                        )
                        Text(
                            text = "Transaksi yang disimpan saat online langsung tersinkron ke cloud.",
                            fontSize = 11.sp,
                            color = SecondaryText
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Text(text = errorMessage!!, color = DangerRed, fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        // Save CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Button(
                onClick = {
                    val minor = CurrencyUtils.parseMajorInputToMinorUnits(amountText)
                    val now = Calendar.getInstance()
                    val todayIso = "%04d-%02d-%02d".format(
                        now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH)
                    )
                    when {
                        dateIso > todayIso -> {
                            errorMessage = "Tanggal transaksi tidak boleh melewati hari ini."
                            return@Button
                        }
                        dateIso == todayIso && isTimeAfterNow(timeDisplay, now) -> {
                            errorMessage = "Waktu transaksi tidak boleh melewati waktu sekarang."
                            return@Button
                        }
                        minor == null || minor <= 0L -> {
                            errorMessage = "Masukkan nominal lebih dari Rp0."
                            return@Button
                        }
                        title.trim().isEmpty() -> {
                            errorMessage = "Judul transaksi wajib diisi."
                            return@Button
                        }
                    }
                    onSave(
                        selectedType,
                        minor,
                        title.trim(),
                        dateIso,
                        timeDisplay,
                        selectedCategory?.id ?: 1L,
                        selectedAsset?.id ?: 1L,
                        description.trim(),
                        { message -> errorMessage = message }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
            ) {
                Text(
                    text = if (isEdit) "Simpan Perubahan" else "Simpan Transaksi",
                    fontSize = 15.sp,
                    color = White
                )
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = if (isEdit) "Batalkan perubahan?" else "Batalkan transaksi?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DarkText
                )
            },
            text = {
                Text(
                    text = "Perubahan yang kamu buat belum disimpan. Yakin ingin membatalkan?",
                    fontSize = 14.sp,
                    color = SecondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        onBackClick()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text("Batal", fontWeight = FontWeight.SemiBold, color = White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDiscardDialog = false },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderColor)
                ) {
                    Text("Lanjut", fontWeight = FontWeight.SemiBold, color = DarkText)
                }
            }
        )
    }
}
