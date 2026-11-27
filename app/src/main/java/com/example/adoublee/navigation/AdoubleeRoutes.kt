package com.example.adoublee.navigation

object AdoubleeRoutes {
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val REGISTER = "register"

    const val HOME = "home"
    const val SOURCES = "sources"
    const val CONFIGS = "configs"
    const val ANALYSES = "analyses"
    const val REPORTS = "reports"
    const val SHARES = "shares"
    const val HISTORY = "history"
    const val PROFILE = "profile"

    const val GUEST_SHARE_ARG_TOKEN = "token"
    const val GUEST_SHARE = "guest_share/{$GUEST_SHARE_ARG_TOKEN}"

    fun guestShare(token: String): String = "guest_share/$token"
}
