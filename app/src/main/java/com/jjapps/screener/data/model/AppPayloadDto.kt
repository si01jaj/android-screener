package com.jjapps.screener.data.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@OptIn(ExperimentalSerializationApi::class)
val ScreenerJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

@Serializable
data class AppPayloadDto(
    val version: Int,
    val generado: String? = null,
    val largo: ProfileDto? = null,
    val corto: ProfileDto? = null,
    val detalle: String? = null,
)

@Serializable
data class ProfileDto(
    val version: Int,
    val perfil: String,
    val titulo: String,
    val sesion: SessionDto,
    @SerialName("generado_texto")
    val generadoTexto: String,
    val vencimiento: String,
    val estructuras: List<StructureDto>,
    val pie: String,
    val frescura: FreshnessDto,
)

@Serializable
data class SessionDto(
    val asof: String,
    @SerialName("hour_et")
    val hourEt: Int,
    val generado: String,
    @SerialName("run_id")
    val runId: Int? = null,
)

@Serializable
data class FreshnessDto(
    val asof: String? = null,
    @SerialName("hoy_et")
    val hoyEt: String? = null,
    @SerialName("mostrar_aviso")
    val mostrarAviso: Boolean,
    val texto: String,
)

@Serializable
data class StructureDto(
    val clave: String,
    val titulo: String,
    val tipo: String,
    val n: Int,
    val aviso: String,
    val vacio: String,
    val items: List<CandidateItemDto>,
)

@Serializable
data class CandidateItemDto(
    val simbolo: String,
    val tag: String,
    val filas: List<LabelValueDto>,
    val detalle: List<LabelValueDto>,
)

@Serializable
data class LabelValueDto(
    val etiqueta: String,
    val texto: String,
)
