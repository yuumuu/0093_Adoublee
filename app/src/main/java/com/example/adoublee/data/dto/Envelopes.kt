package com.example.adoublee.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Wrapper respons satuan `{ "data": T }` dari backend Laravel. */
@Serializable
data class DataEnvelope<T>(
    val data: T
)

/** Wrapper respons daftar Laravel CursorPaginator. */
@Serializable
data class CursorPageDto<T>(
    val data: List<T> = emptyList(),
    @SerialName("per_page") val perPage: Int = 20,
    @SerialName("next_cursor") val nextCursor: String? = null,
    @SerialName("prev_cursor") val prevCursor: String? = null
)
