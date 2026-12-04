package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import java.util.concurrent.ConcurrentHashMap

private val parsedColorCache = ConcurrentHashMap<String, Color>()

/**
 * Parses a hex color string with an in-memory cache so Composables, LazyColumn rows,
 * and Canvas draw passes never repeatedly allocate or throw on malformed hex inputs.
 */
fun parseHexColor(hex: String?, fallback: Color = Color(0xFFA7F3D0)): Color {
    if (hex.isNullOrBlank()) return fallback
    val key = hex.trim()
    parsedColorCache[key]?.let { return it }
    val parsed = try {
        Color(android.graphics.Color.parseColor(key))
    } catch (_: Exception) {
        fallback
    }
    if (parsedColorCache.size < 256) {
        parsedColorCache[key] = parsed
    }
    return parsed
}
