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
    const val CONFIG_ARG_ID = "configId"
    const val CONFIG_ARG_SOURCE_ID = "sourceId"
    const val CONFIG_CREATE = "configs/new?$CONFIG_ARG_SOURCE_ID={$CONFIG_ARG_SOURCE_ID}"
    const val CONFIG_EDIT = "configs/{$CONFIG_ARG_ID}/edit"

    const val ANALYSES = "analyses"
    const val ANALYSIS_ARG_ID = "analysisId"
    const val ANALYSIS_ARG_SOURCE_ID = "sourceId"
    const val ANALYSIS_CREATE = "analyses/new?$ANALYSIS_ARG_SOURCE_ID={$ANALYSIS_ARG_SOURCE_ID}"
    const val ANALYSIS_DETAIL = "analyses/{$ANALYSIS_ARG_ID}"

    const val REPORTS = "reports"
    const val REPORT_ARG_ID = "reportId"
    const val REPORT_DETAIL = "reports/{$REPORT_ARG_ID}"
    const val OFFLINE_EXPORTS = "reports/offline"

    const val SHARE_ARG_REPORT_ID = "reportId"
    const val SHARES = "shares?$SHARE_ARG_REPORT_ID={$SHARE_ARG_REPORT_ID}"
    const val HISTORY = "history"
    const val PROFILE = "profile"

    const val GUEST_SHARE_ARG_TOKEN = "token"
    const val GUEST_SHARE = "guest_share/{$GUEST_SHARE_ARG_TOKEN}"

    fun sourceDetail(id: Long): String = "sources/$id"
    fun configCreate(sourceId: Long = -1L): String = "configs/new?$CONFIG_ARG_SOURCE_ID=$sourceId"
    fun configEdit(configId: Long): String = "configs/$configId/edit"
    fun analysisCreate(sourceId: Long = -1L): String = "analyses/new?$ANALYSIS_ARG_SOURCE_ID=$sourceId"
    fun analysisDetail(id: Long): String = "analyses/$id"
    fun reportDetail(id: Long): String = "reports/$id"
    fun shares(reportId: Long = -1L): String = "shares?$SHARE_ARG_REPORT_ID=$reportId"
    fun guestShare(token: String): String = "guest_share/$token"
}
