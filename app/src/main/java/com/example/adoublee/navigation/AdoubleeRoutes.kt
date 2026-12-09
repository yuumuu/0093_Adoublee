package com.example.adoublee.navigation

object AdoubleeRoutes {
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val REGISTER = "register"

    const val HOME = "home"
    const val SOURCES = "sources"
    const val ADD_SOURCE = "sources/add"
    const val SOURCE_DETAIL_ARG_ID = "sourceId"
    const val SOURCE_DETAIL = "sources/{$SOURCE_DETAIL_ARG_ID}"

    const val CONFIGS = "configs"
    const val ANALYSES = "analyses"
    const val REPORTS = "reports"
    const val SHARES = "shares"
    const val HISTORY = "history"
    const val PROFILE = "profile"

    const val GUEST_SHARE_ARG_TOKEN = "token"
    const val GUEST_SHARE = "guest_share/{$GUEST_SHARE_ARG_TOKEN}"

    fun sourceDetail(id: Long): String = "sources/$id"
    fun guestShare(token: String): String = "guest_share/$token"
}
