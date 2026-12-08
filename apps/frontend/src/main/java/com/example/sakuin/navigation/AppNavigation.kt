package com.example.sakuin.navigation

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.sakuin.data.*
import com.example.sakuin.ui.screens.*
import kotlinx.coroutines.launch

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val sessionManager = remember(context) { SessionManager(context) }
    val authRepository = remember(sessionManager) { AuthRepository(sessionManager = sessionManager) }
    val financeRepository = remember(sessionManager, context) { FinanceRepository(sessionManager, context) }
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val currentCalendar = remember { java.util.Calendar.getInstance() }

    var transactions by remember { mutableStateOf<List<TransactionItem>>(emptyList()) }
    var categories by remember { mutableStateOf<List<CategoryItem>>(emptyList()) }
    var assets by remember { mutableStateOf<List<AssetItem>>(emptyList()) }
    var syncState by remember { mutableStateOf(SyncState.SYNCED) }
    var pendingChanges by remember { mutableIntStateOf(0) }
    var selectedYear by remember { mutableIntStateOf(currentCalendar.get(java.util.Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(currentCalendar.get(java.util.Calendar.MONTH) + 1) }

    fun refreshDashboard() {
        scope.launch {
            syncState = SyncState.SYNCING
            val data = financeRepository.loadDashboard()
            transactions = data.transactions
            categories = data.categories
            assets = data.assets
            syncState = data.syncState
            pendingChanges = financeRepository.pendingChangeCount()
        }
    }

    LaunchedEffect(Unit) {
        if (sessionManager.isLoggedIn()) {
            refreshDashboard()
        }
    }

    DisposableEffect(context, sessionManager) {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch {
                    if (sessionManager.isLoggedIn()) {
                        syncState = SyncState.SYNCING
                        val status = financeRepository.syncPending()
                        val data = financeRepository.loadDashboard()
                        transactions = data.transactions
                        categories = data.categories
                        assets = data.assets
                        pendingChanges = financeRepository.pendingChangeCount()
                        syncState = if (status == SyncState.ERROR) status else data.syncState
                    }
                }
            }
        }
        val request = NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
        connectivity.registerNetworkCallback(request, callback)
        onDispose { runCatching { connectivity.unregisterNetworkCallback(callback) } }
    }

    NavHost(
        navController = navController,
        startDestination = "splash"
    ) {

        composable("splash") {
            SplashScreen(
                onFinished = {
                    val target = if (sessionManager.isLoggedIn()) "beranda" else "login"
                    navController.navigate(target) {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }

        composable("login") {
            LoginScreen(
                authRepository = authRepository,
                onRegisterClick = { navController.navigate("register") },
                onLoginSuccess = { session ->
                    sessionManager.saveSession(session)
                    refreshDashboard()
                    navController.navigate("beranda") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("register") {
            RegisterScreen(
                authRepository = authRepository,
                onLoginClick = { navController.popBackStack() },
                onBackClick = { navController.popBackStack() },
                onRegisterSuccess = { session ->
                    sessionManager.saveSession(session)
                    refreshDashboard()
                    navController.navigate("beranda") {
                        popUpTo("register") { inclusive = true }
                    }
                }
            )
        }

        composable("beranda") {
            BerandaScreen(
                transactions = transactions,
                categories = categories,
                assets = assets,
                syncState = syncState,
                selectedYear = selectedYear,
                selectedMonth = selectedMonth,
                onPreviousMonth = {
                    if (selectedMonth == 1) {
                        selectedMonth = 12
                        selectedYear -= 1
                    } else {
                        selectedMonth -= 1
                    }
                },
                onNextMonth = {
                    if (selectedMonth == 12) {
                        selectedMonth = 1
                        selectedYear += 1
                    } else {
                        selectedMonth += 1
                    }
                },
                onMonthYearSelected = { year, month ->
                    selectedYear = year
                    selectedMonth = month
                },
                onRetrySync = {
                    scope.launch {
                        syncState = SyncState.SYNCING
                        val after = financeRepository.syncPending()
                        val data = financeRepository.loadDashboard()
                        transactions = data.transactions
                        categories = data.categories
                        assets = data.assets
                        syncState = if (after == SyncState.ERROR) SyncState.ERROR else data.syncState
                        pendingChanges = financeRepository.pendingChangeCount()
                    }
                },
                onTransactionClick = { tx ->
                    navController.navigate("transaction/detail/${tx.id}")
                },
                onAddClick = {
                    navController.navigate("transaction/add")
                },
                onProfileClick = {
                    navController.navigate("profile") {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable("transaction/add") {
            TransactionFormScreen(
                existing = null,
                categories = categories,
                assets = assets,
                syncState = syncState,
                onBackClick = { navController.popBackStack() },
                onSave = { type, amountMinor, title, dateIso, timeDisplay, catId, assetId, desc, onFailure ->
                    scope.launch {
                        val res = financeRepository.createTransaction(
                            title = title,
                            type = type,
                            amountMinorUnits = amountMinor,
                            categoryId = catId,
                            assetId = assetId,
                            dateIso = dateIso,
                            timeDisplay = timeDisplay,
                            description = desc
                        )
                        res.onSuccess { created ->
                            transactions = listOf(created) + transactions
                            syncState = if (created.isSynced) SyncState.SYNCED else SyncState.OFFLINE
                            pendingChanges = financeRepository.pendingChangeCount()
                            navController.popBackStack()
                        }
                        res.onFailure { error ->
                            onFailure(
                                if (error.message.equals("insufficient balance", ignoreCase = true)) {
                                    "Saldo tidak mencukupi untuk pengeluaran ini."
                                } else {
                                    error.message ?: "Transaksi gagal disimpan. Coba lagi."
                                }
                            )
                        }
                    }
                }
            )
        }

        composable(
            route = "transaction/detail/{txId}",
            arguments = listOf(navArgument("txId") { type = NavType.LongType })
        ) { backStackEntry ->
            val txId = backStackEntry.arguments?.getLong("txId") ?: 0L
            val tx = transactions.firstOrNull { it.id == txId }
            if (tx == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                val catName = categories.firstOrNull { it.id == tx.categoryId }?.name ?: "Lainnya"
                val assetName = assets.firstOrNull { it.id == tx.assetId }?.name ?: "Tunai"
                var deleteError by remember { mutableStateOf<String?>(null) }
                TransactionDetailScreen(
                    transaction = tx,
                    categoryName = catName,
                    assetName = assetName,
                    deleteError = deleteError,
                    onBackClick = { navController.popBackStack() },
                    onEditClick = { navController.navigate("transaction/edit/${tx.id}") },
                    onDeleteConfirm = {
                        deleteError = null
                        scope.launch {
                            financeRepository.deleteTransaction(tx.id)
                                .onSuccess {
                                    transactions = transactions.filterNot { it.id == tx.id }
                                    pendingChanges = financeRepository.pendingChangeCount()
                                    navController.popBackStack()
                                }
                                .onFailure { error ->
                                    deleteError = if (error.message.equals("insufficient balance", ignoreCase = true)) {
                                        "Saldo tidak mencukupi untuk menghapus transaksi ini."
                                    } else {
                                        error.message ?: "Gagal menghapus transaksi."
                                    }
                                }
                        }
                    }
                )
            }
        }

        composable(
            route = "transaction/edit/{txId}",
            arguments = listOf(navArgument("txId") { type = NavType.LongType })
        ) { backStackEntry ->
            val txId = backStackEntry.arguments?.getLong("txId") ?: 0L
            val tx = transactions.firstOrNull { it.id == txId }
            if (tx == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                TransactionFormScreen(
                    existing = tx,
                    categories = categories,
                    assets = assets,
                    syncState = syncState,
                    onBackClick = { navController.popBackStack() },
                    onSave = { type, amountMinor, title, dateIso, timeDisplay, catId, assetId, desc, onFailure ->
                        val updated = tx.copy(
                            type = type,
                            amountMinorUnits = amountMinor,
                            title = title,
                            dateIso = dateIso,
                            timeDisplay = timeDisplay,
                            categoryId = catId,
                            assetId = assetId,
                            description = desc
                        )
                        scope.launch {
                            financeRepository.updateTransaction(updated).onSuccess { saved ->
                                transactions = transactions.map { if (it.id == saved.id) saved else it }
                                pendingChanges = financeRepository.pendingChangeCount()
                                navController.popBackStack()
                            }
                                .onFailure { error ->
                                    onFailure(
                                        if (error.message.equals("insufficient balance", ignoreCase = true)) {
                                            "Saldo tidak mencukupi untuk pengeluaran ini."
                                        } else {
                                            error.message ?: "Transaksi gagal disimpan. Coba lagi."
                                        }
                                    )
                                }
                        }
                    }
                )
            }
        }

        composable("profile") {
            val session = sessionManager.getSession()
            ProfileScreen(
                username = session?.username ?: "username",
                email = session?.email ?: "user@email.com",
                pendingChanges = pendingChanges,
                syncState = syncState,
                onHomeClick = {
                    navController.navigate("beranda") {
                        popUpTo("beranda") { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onLogoutClick = {
                    sessionManager.clearSession()
                    transactions = emptyList()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onBackupClick = { navController.navigate("backup") },
                onRestoreClick = { navController.navigate("restore") }
            )
        }

        composable("backup") {
            BackupScreen(
                pendingChanges = pendingChanges,
                syncState = syncState,
                onSyncClick = {
                    scope.launch {
                        syncState = SyncState.SYNCING
                        syncState = financeRepository.syncPending()
                        val data = financeRepository.loadDashboard()
                        transactions = data.transactions
                        categories = data.categories
                        assets = data.assets
                        if (syncState != SyncState.ERROR) syncState = data.syncState
                        pendingChanges = financeRepository.pendingChangeCount()
                    }
                },
                onBackClick = { navController.popBackStack() },
                onHomeClick = {
                    navController.navigate("beranda") {
                        popUpTo("beranda") { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onProfileClick = { navController.popBackStack() }
            )
        }

        composable("restore") {
            RestoreScreen(
                cachedTransactions = transactions.size,
                onReloadClick = { refreshDashboard() },
                onBackClick = { navController.popBackStack() },
                onHomeClick = {
                    navController.navigate("beranda") {
                        popUpTo("beranda") { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onProfileClick = { navController.popBackStack() }
            )
        }
    }
}
