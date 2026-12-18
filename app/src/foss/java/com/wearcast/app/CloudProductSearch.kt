package com.wearcast.app

import android.content.Context
import androidx.compose.runtime.Composable

internal fun cloudResearchProviders(): List<ProductResearchProvider> = emptyList()
internal fun executeCloudProductResearch(context: Context, route: ProductResearchRoute, query: String): ProductResearchOutcome? = null

@Composable
internal fun CloudResearchSettings(provider: ProductResearchProvider, enabled: Boolean, model: String,
                                   onModel: (String) -> Unit, onReady: (Boolean) -> Unit) = Unit

@Composable
internal fun GroundedResearchDialog(result: ProductResearchOutcome.Grounded, onClose: () -> Unit) = Unit
