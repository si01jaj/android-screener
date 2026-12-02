package com.jjapps.screener.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RefreshResponseDto(
    val estado: String,
    val detalle: String? = null,
    val mensaje: String? = null,
)

@Serializable
data class StatusResponseDto(
    val estado: String,
    val iniciado: String? = null,
    val terminado: String? = null,
    val error: String? = null,
    @SerialName("edad_s")
    val edadS: Int? = null,
    @SerialName("min_gap_s")
    val minGapS: Int? = null,
    val largo: StatusProfileSummaryDto? = null,
    val corto: StatusProfileSummaryDto? = null,
)

@Serializable
data class StatusProfileSummaryDto(
    val asof: String? = null,
    val generado: String? = null,
    val n: Int? = null,
)
