package com.example.sakuin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sakuin.data.AuthRepository
import com.example.sakuin.data.UserSession
import com.example.sakuin.ui.components.*
import com.example.sakuin.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(
    authRepository: AuthRepository = remember { AuthRepository() },
    onLoginClick: () -> Unit,
    onBackClick: () -> Unit,
    onRegisterSuccess: (UserSession) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ArrowBack,
                    contentDescription = "Kembali",
                    tint = DarkText
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "Buat akun",
                fontSize = 18.sp,
                fontWeight = FontWeight.Normal,
                color = DarkText
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
        ) {

        Spacer(modifier = Modifier.height(20.dp))

        SakuinLogo2()

        Spacer(modifier = Modifier.height(25.dp))

        Text(
            text = "Mulai atur keuanganmu.",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Daftar sekarang untuk mulai mencatat dan mengelola keuanganmu.",
            fontSize = 14.sp,
            lineHeight = 22.sp,
            color = SecondaryText
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Username",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = DarkText
        )

        Spacer(modifier = Modifier.height(8.dp))

        AuthTextField(
            value = username,
            onValueChange = {
                username = it
                errorMessage = null
            },
            placeholder = "Masukkan nama pengguna",
            leadingIcon = Icons.Outlined.Person
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Email",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = DarkText
        )

        Spacer(modifier = Modifier.height(8.dp))

        AuthTextField(
            value = email,
            onValueChange = {
                email = it
                errorMessage = null
            },
            placeholder = "nama@email.com",
            leadingIcon = Icons.Outlined.Email,
            keyboardType = KeyboardType.Email
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Password",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = DarkText
        )

        Spacer(modifier = Modifier.height(8.dp))

        AuthTextField(
            value = password,
            onValueChange = {
                password = it
                errorMessage = null
            },
            placeholder = "Masukkan password",
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true
        )

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = "Gunakan minimal 8 karakter.",
            fontSize = 11.sp,
            color = SecondaryText
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Konfirmasi Password",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = DarkText
        )

        Spacer(modifier = Modifier.height(8.dp))

        AuthTextField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                errorMessage = null
            },
            placeholder = "Konfirmasi password",
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true
        )

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage!!,
                color = DangerRed,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        Button(
            onClick = {
                val trimmedUser = username.trim()
                val trimmedEmail = email.trim()
                when {
                    trimmedUser.length < 3 -> {
                        errorMessage = "Username minimal 3 karakter."
                        return@Button
                    }
                    trimmedEmail.isEmpty() -> {
                        errorMessage = "Email wajib diisi."
                        return@Button
                    }
                    password.length < 8 -> {
                        errorMessage = "Password minimal 8 karakter."
                        return@Button
                    }
                    password != confirmPassword -> {
                        errorMessage = "Konfirmasi password tidak cocok."
                        return@Button
                    }
                }
                isLoading = true
                errorMessage = null
                scope.launch {
                    val result = authRepository.register(trimmedUser, trimmedEmail, password)
                    isLoading = false
                    result
                        .onSuccess { session -> onRegisterSuccess(session) }
                        .onFailure { err -> errorMessage = err.message ?: "Gagal mendaftar." }
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryGreen
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = White,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = "Buat akun",
                    fontSize = 15.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sudah punya akun? ",
                fontSize = 14.sp,
                color = SecondaryText
            )

            TextButton(
                onClick = onLoginClick,
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = "Masuk",
                    fontSize = 14.sp,
                    color = PrimaryGreen
                )
            }
        }
        }
    }
}
