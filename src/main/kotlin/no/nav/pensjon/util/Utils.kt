package no.nav.pensjon.util

import tools.jackson.core.type.TypeReference
import tools.jackson.databind.DeserializationFeature
import tools.jackson.module.kotlin.jacksonMapperBuilder

fun String?.scrable() = if (this == null || this.length < 6 ) this else this.dropLast(5) + "xxxxx"

inline fun <reified T : Any> typeRefs(): TypeReference<T> = object : TypeReference<T>() {}

inline fun <reified T : Any> fromJson2Any(json: String, typeRef: TypeReference<T> = typeRefs(), failonunknown: Boolean = true): T {
    return jacksonMapperBuilder()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, failonunknown)
        .disable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
        .build()
        .readValue(json, typeRef)
}
