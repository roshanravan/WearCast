package com.wearcast.app

import android.content.SharedPreferences
import androidx.compose.material3.*
import androidx.compose.runtime.*

internal val garmentFields = listOf("Base", "Middle", "Outer", "Lower", "Footwear", "Socks", "Accessories", "Equipment")
private val icons = listOf("👕", "🧶", "🧥", "👖", "🥾", "🧦", "🧤", "🎒")
internal val liveFields = garmentFields + listOf("Location","Weather","Wind","Gusts","Rain","Humidity","UV","AQI","Advisory","Activity","Source","Time")
internal data class LiveText(val title: String, val collapsed: String, val expanded: String)

internal data class Studio(
    val mode: String = "Balanced", val illustrated: Boolean = true,
    val order: List<String> = liveFields, val hidden: Set<String> = emptySet(),
    val title: String = "", val compact: Boolean = false, val owned: Boolean = false
) {
    fun format(fields: Map<String,String>, basis: String, safety: List<String>): LiveText {
        val selected = when(mode) {
            "Minimal" -> emptyList()
            "Custom" -> order - hidden
            "Detailed" -> liveFields
            else -> garmentFields + listOf("Location","Weather","Time")
        }
        fun render(key: String): String? {
            val text = fields[key]?.takeIf { it.isNotBlank() } ?: return null
            val icon = icons.getOrNull(garmentFields.indexOf(key)) ?: if (key == "Weather") "🌡" else null
            return if (illustrated && icon != null) "$icon $text" else text
        }
        val essential = listOf("Outer","Middle","Footwear","Base","Lower","Equipment")
            .mapNotNull(::render).take(3).joinToString(" · ").ifBlank { "Open WearCast for advice" }
        val clothing = selected.filter { it in garmentFields }.mapNotNull(::render)
        val meta = selected.filterNot { it in garmentFields }.mapNotNull(::render)
        val lines = clothing.chunked(2).map { it.joinToString(" · ") }.ifEmpty { listOf(essential) } +
            safety.distinct() + listOf((listOf(basis) + meta).joinToString(" · "))
        return LiveText(title.takeIf { mode == "Custom" && it.isNotBlank() } ?: "What to Wear Now",
            essential, lines.joinToString(if (mode == "Custom" && compact) " · " else "\n"))
    }

    fun save(p: SharedPreferences) {
        p.edit().putString("studio.mode", mode).putBoolean("studio.icons", illustrated)
            .putString("studio.order",order.joinToString("|")).putStringSet("studio.hidden",hidden)
            .putString("studio.title", title).putBoolean("studio.compact",compact)
            .putBoolean("studio.owned",owned).apply()
    }

    companion object {
        fun read(p: SharedPreferences) = Studio(p.getString("studio.mode",null) ?: "Balanced",
            p.getBoolean("studio.icons",true),
            (p.getString("studio.order",null).orEmpty().split("|").filter { it in liveFields } + liveFields).distinct(),
            p.getStringSet("studio.hidden",null).orEmpty().toSet(), p.getString("studio.title",null).orEmpty(),
            p.getBoolean("studio.compact",false), p.getBoolean("studio.owned",false))
    }
}

@Composable
internal fun NotificationStudio(prefs: SharedPreferences, refresh: () -> Unit) {
    var studio by remember { mutableStateOf(Studio.read(prefs)) }
    fun apply(value: Studio) {
        studio = value
        value.save(prefs)
        refresh()
    }
    Text("Notification Studio", style = MaterialTheme.typography.titleLarge)
    Choices("WearCast Live",listOf("Minimal","Balanced","Detailed","Custom"),studio.mode) {
        apply(studio.copy(mode = it))
    }
    FilterChip(studio.illustrated,{ apply(studio.copy(illustrated = !studio.illustrated)) },{ Text("Garment icons") })
    val sample = studio.format(liveFields.zip(listOf("Tee","Fleece","Coat","Jeans","Boots","Wool socks",
        "Gloves","Pack","New York","2°C · Feels −2°C","Wind 16 km/h","Gusts 24 km/h","Rain 5%",
        "Humidity 60%","UV 2","AQI 27","Use caution","Walking","Open-Meteo","09:00")).toMap(),"Hourly forecast estimate",emptyList())
    Text("Example · collapsed", style = MaterialTheme.typography.labelLarge)
    Text(sample.title, style = MaterialTheme.typography.titleMedium)
    Text(sample.collapsed)
    Text("Expanded", style = MaterialTheme.typography.labelLarge)
    Text(sample.expanded)
    Text("Android may shorten long notifications. Essential advice and forecast status stay visible in the layout.")
    if (studio.mode == "Custom") {
        OutlinedTextField(studio.title,{ apply(studio.copy(title = it.take(40))) }, singleLine=true, label={ Text("Title") })
        FilterChip(studio.compact,{ apply(studio.copy(compact = !studio.compact)) },{ Text("Compact text") })
        FilterChip(studio.owned,{ apply(studio.copy(owned = !studio.owned)) },{ Text("Include exact owned garment names") })
        Text("Tap fields to include or hide them. Drag to reorder within clothing or weather.")
        FieldOrder(studio.order,studio.hidden) { order,hidden -> apply(studio.copy(order=order,hidden=hidden)) }
    }
}
