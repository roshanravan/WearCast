@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.wearcast.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.annotation.DrawableRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

@DrawableRes
internal fun LifestylePreset.iconRes(): Int = when (this) {
    LifestylePreset.BALANCED -> R.drawable.wc_partly
    LifestylePreset.MOSTLY_INDOORS -> R.drawable.wc_home
    LifestylePreset.MOSTLY_OUTDOORS -> R.drawable.wc_hike
    LifestylePreset.MOSTLY_DRIVING -> R.drawable.wc_car
    LifestylePreset.OFFICE_WORKER -> R.drawable.wc_work
    LifestylePreset.WALKING_COMMUTER -> R.drawable.wc_walk
    LifestylePreset.PUBLIC_TRANSPORT -> R.drawable.wc_transit
    LifestylePreset.FREQUENT_TRANSITIONS -> R.drawable.wc_transitions
    LifestylePreset.OUTDOOR_WORKER -> R.drawable.wc_helmet
    LifestylePreset.CUSTOM -> R.drawable.wc_preferences
}

@Composable
internal fun LifestyleProfileControls(
    profile: LifestyleProfile,
    fahrenheit: Boolean,
    brief: Boolean,
    onChange: (LifestyleProfile) -> Unit
) {
    var expanded by remember { mutableStateOf(!profile.isLegacyDefault) }
    var periodOpen by remember { mutableStateOf(false) }
    var minutesText by remember(profile.optionalMinutes) { mutableStateOf(profile.optionalMinutes?.toString().orEmpty()) }
    var indoorTempText by remember(profile.optionalIndoorTempC, fahrenheit) {
        mutableStateOf(profile.optionalIndoorTempC?.let {
            if (fahrenheit) (it * 1.8 + 32).roundToInt().toString() else it.roundToInt().toString()
        }.orEmpty())
    }

    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Daily Lifestyle & Exposure", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            Text(
                "Profile-specific daily routine. Balanced preserves standard recommendations; other presets organize layers into Wear now, Remove indoors, and Carry or pack without reducing mandatory outdoor protection.",
                style = MaterialTheme.typography.bodySmall
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LifestylePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = profile.preset == preset,
                        onClick = {
                            onChange(profile.copy(preset = preset, updatedAt = System.currentTimeMillis()))
                        },
                        leadingIcon = { WearIcon(preset.iconRes(), size = 18) },
                        label = { Text(preset.label) }
                    )
                }
            }
            Text(profile.preset.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (!brief) {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Hide exposure & climate options" else "Exposure duration, indoor & vehicle climate")
                }
                if (expanded) {
                    Text("Planned outdoor exposure", style = MaterialTheme.typography.titleSmall)
                    Text("Planning buckets only — not medically safe exposure limits.", style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExposureDuration.entries.forEach { bucket ->
                            FilterChip(
                                selected = profile.exposureBucket == bucket,
                                onClick = { onChange(profile.copy(exposureBucket = bucket, updatedAt = System.currentTimeMillis())) },
                                label = { Text(bucket.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { raw ->
                            val clean = raw.filter(Char::isDigit).take(4)
                            minutesText = clean
                            val parsed = clean.toIntOrNull()?.takeIf { it in 1..1440 }
                            onChange(profile.copy(optionalMinutes = parsed, updatedAt = System.currentTimeMillis()))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Optional planned outdoor minutes (1–1440)") },
                        singleLine = true
                    )

                    Text("Indoor climate", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ClimateControl.entries.forEach { climate ->
                            FilterChip(
                                selected = profile.indoorClimate == climate,
                                onClick = { onChange(profile.copy(indoorClimate = climate, updatedAt = System.currentTimeMillis())) },
                                label = { Text(climate.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = indoorTempText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' || it == '-' }.take(5)
                            indoorTempText = clean
                            val parsed = clean.toDoubleOrNull()?.let { value ->
                                val tempC = if (fahrenheit) (value - 32.0) / 1.8 else value
                                tempC.takeIf { it in 5.0..40.0 }
                            }
                            onChange(profile.copy(optionalIndoorTempC = parsed, updatedAt = System.currentTimeMillis()))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Optional indoor temperature (${if (fahrenheit) "°F" else "°C"})") },
                        singleLine = true
                    )

                    Text("Vehicle climate", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ClimateControl.entries.forEach { climate ->
                            FilterChip(
                                selected = profile.vehicleClimate == climate,
                                onClick = { onChange(profile.copy(vehicleClimate = climate, updatedAt = System.currentTimeMillis())) },
                                label = { Text(climate.label) }
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = profile.preferRemovable,
                            onClick = { onChange(profile.copy(preferRemovable = !profile.preferRemovable, updatedAt = System.currentTimeMillis())) },
                            label = { Text("Prefer removable layers") }
                        )
                        FilterChip(
                            selected = profile.outsideStops,
                            onClick = { onChange(profile.copy(outsideStops = !profile.outsideStops, updatedAt = System.currentTimeMillis())) },
                            label = { Text("Outdoor stops") }
                        )
                        FilterChip(
                            selected = profile.commuteSegments,
                            onClick = { onChange(profile.copy(commuteSegments = !profile.commuteSegments, updatedAt = System.currentTimeMillis())) },
                            label = { Text("Commute transitions") }
                        )
                        FilterChip(
                            selected = profile.heatedSeats,
                            onClick = { onChange(profile.copy(heatedSeats = !profile.heatedSeats, updatedAt = System.currentTimeMillis())) },
                            label = { Text("Heated seats") }
                        )
                    }

                    TextButton(onClick = { periodOpen = !periodOpen }) {
                        Text(if (periodOpen) "Hide morning / afternoon / evening exposure" else "Set per-period exposure")
                    }
                    if (periodOpen) {
                        LifestyleProfile.validPeriods.forEach { period ->
                            Text(period.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ExposureDuration.entries.forEach { bucket ->
                                    val selected = (profile.perPeriodExposure[period] ?: ExposureDuration.UNKNOWN) == bucket
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            val updated = profile.perPeriodExposure.toMutableMap()
                                            if (bucket == ExposureDuration.UNKNOWN) updated.remove(period) else updated[period] = bucket
                                            onChange(profile.copy(perPeriodExposure = updated, updatedAt = System.currentTimeMillis()))
                                        },
                                        label = { Text(bucket.label) }
                                    )
                                }
                            }
                        }
                    }

                    if (!profile.isLegacyDefault) {
                        TextButton(onClick = { onChange(LifestyleProfile(id = profile.id)) }) {
                            Text("Reset lifestyle to Balanced")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TodaysLifestyleButton(
    durable: LifestyleProfile,
    override: TodayLifestyleOverride?,
    profileId: String,
    locationId: String,
    zoneId: ZoneId,
    now: Instant,
    fahrenheit: Boolean,
    onOverride: (TodayLifestyleOverride?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val active = override?.takeIf { it.isActive(profileId, locationId, zoneId, now) }
    val label = if (active != null) "Today’s Lifestyle · ${active.profile.preset.label}" else "Today’s Lifestyle"
    val buttonIcon = (active?.profile ?: durable).preset.iconRes()
    TextButton(onClick = { open = true }) {
        WearIcon(buttonIcon, size = 18)
        Spacer(Modifier.width(6.dp))
        Text(label)
    }
    if (open) {
        var draft by remember(active, durable) { mutableStateOf(active?.profile ?: durable) }
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("Today’s Lifestyle") },
            text = {
                Column(
                    Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Temporary override for this profile and city today (expires at local midnight in ${zoneId.id}). Does not change your saved profile or background widgets.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    LifestyleProfileControls(draft, fahrenheit, brief = false) { draft = it }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (draft == durable) onOverride(null)
                    else onOverride(TodayLifestyleOverride.forToday(profileId, locationId, zoneId, now, draft))
                    open = false
                }) { Text("Apply today") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onOverride(null)
                    open = false
                }) { Text("Restore profile default") }
            }
        )
    }
}

@Composable
internal fun LifestylePlanSummaryCard(plan: LifestyleOutfitPlan) {
    if (!plan.changedFromLegacy) return
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WearIcon(
                    plan.resolved.effective.preset.iconRes(),
                    size = 20,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    "Lifestyle layering · ${plan.resolved.effective.preset.label}",
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            for (placement in listOf(
                ItemPlacement.WEAR_NOW,
                ItemPlacement.REMOVE_INDOORS,
                ItemPlacement.ADD_WHEN_OUTSIDE,
                ItemPlacement.CARRY_OR_PACK
            )) {
                val items = plan.byPlacement(placement)
                if (items.isNotEmpty()) {
                    Text(
                        "${placement.label}: ${items.joinToString { it.displayName }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            if (plan.notes.isNotEmpty()) {
                HorizontalDivider()
                plan.notes.take(3).forEach { note ->
                    Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
    }
}
