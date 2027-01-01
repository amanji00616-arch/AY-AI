package com.example.core

/**
 * Explicit, honest connection state across the app.
 * Never silently switches between cloud AI and offline mode.
 */
enum class ConnectionStatus(val label: String, val detail: String) {
    ONLINE("ONLINE", "Connected — cloud AI available via configured API"),
    OFFLINE("OFFLINE", "No internet — local tools, notes, tasks & offline TTS available"),
    CONNECTING("CONNECTING", "Sending request to configured AI provider…"),
    API_ERROR("API ERROR", "Provider error — check API Management or retry")
}
