package com.example.sakuin.data

object ApiConfig {
    // Android emulator loopback to host machine's localhost:8080 (Sakuin Go backend).
    // Update this URL for physical devices or staging/production environments.
    const val BASE_URL = "https://e4jwf1-ip-140-213-190-244.tunnelmole.net"
    const val CONNECT_TIMEOUT_MS = 10_000
    const val READ_TIMEOUT_MS = 10_000
}
