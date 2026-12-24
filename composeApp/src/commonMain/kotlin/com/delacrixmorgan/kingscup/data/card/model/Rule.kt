package com.delacrixmorgan.kingscup.data.card.model

import org.jetbrains.compose.resources.StringResource

/** What a card tells people to do. */
sealed interface Rule

/** Comes with the app and follows its language. Saved by [id], so an id must never change. */
abstract class BuiltInRule(
    val id: String,
    val emoji: StringResource,
    val label: StringResource,
    val description: StringResource,
) : Rule

/** Typed in by a player, and shown as typed in every language. */
data class CustomRule(
    val emoji: String,
    val label: String,
    val description: String,
) : Rule
